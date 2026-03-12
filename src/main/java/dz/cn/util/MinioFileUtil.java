package dz.cn.util;

import io.minio.*;
import io.minio.Result;
import io.minio.http.Method;
import io.minio.messages.DeleteError;
import io.minio.messages.DeleteObject;
import jakarta.annotation.Resource;
import lombok.Data;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.*;

/**
 * ClassName:MinioFileUtil
 * Description:
 * 本类为高度集成的 Minio 文件上传的工具类。
 * 提供了：七 种方法
 *      1.单线程分片上传
 *      2.多线程分片上传
 *      3.预签名分片上传、预签名合并
 *      4.普通上传（可选同步上传或者异步上传）
 *      5.获取文件的下载链接
 *      6.获取Minio的连接对象
 *  每种分片上传的方法，都实现了：断点上传、秒传的功能
 * @Author:独酌
 * @Create:2024/12/8 11:21
 */
@Slf4j
@Component
public class MinioFileUtil {

    /*
    Redis操作对象
     */
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    /*
    Minio的连接对象
     */
    @Getter //增加可扩展、自定义性，用于获取连接对象，直接用类名掉用 【MinioFileUtil.getMINIO_CLIENT()】
    private static final MinioClient MINIO_CLIENT;

    /*
    顶层目录
     */
    private static final String BUCKET;

    /*
    分片临时目录
     */
    private static final String BUCKET_TEMP;

    /*
    分片集合 Redis 前缀，用于存储文件的分片信息，利用zset集合
     */
    private static final String REDIS_SHARD_SET_PREFIX;

    /*
    总分片数 Redis 前缀
     */
    private static final String REDIS_ALL_SHARD_COUNT_PREFIX;

    /*
    分片自增数 Redis 前缀（多线程开启时，自增键，用于判断合并分片的时机）
     */
    private static final String REDIS_AUTO_ADD_PREFIX;

    /*
    创建线程池
     */
    private static final ExecutorService EXECUTOR_SERVICE;

    /*
    主机 + 端口
     */
    private static final String HOST;

    static {
        BUCKET = "dz-blog";
        BUCKET_TEMP = "temp";
        REDIS_SHARD_SET_PREFIX = "fileShardList: ";
        REDIS_ALL_SHARD_COUNT_PREFIX = "allShardCount: ";
        REDIS_AUTO_ADD_PREFIX = "autoAddShardCount: ";
        HOST = "http://123.57.144.143:9000";
        MINIO_CLIENT = MinioClient.builder()
                .endpoint(HOST)
                .credentials("minioadmin", "minioadmin")
                .build();
        EXECUTOR_SERVICE = new ThreadPoolExecutor(
                5,
                5,
                0,
                TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(),
                new ThreadPoolExecutor.DiscardPolicy()
        );

        try {
            buildBucket(BUCKET);
            log.info("Minio 初始化成功");
        } catch (Exception e) {
            log.error("Minio连接失败！",e);
        }
    }

    /**
     * 单线程文件分片上传
     * 优点：前端显示的进度与后端统一，即：前端显示上传成功，后端也同时上传成功
     *      服务器资源消耗少
     * 缺点：传输速度慢
     * @param minioFile 文件上传的参数
     * @return 返回上传结果
     */
    public boolean uploadFileByShardsSingleThread(MinioFile minioFile){
        MultipartFile file = minioFile.getFile();
        String md5 = minioFile.getMd5File();
        Integer shardNum = minioFile.getShardNum();
        Integer allShardNum = minioFile.getAllShardNum();
        if(file == null || file.getSize() == 0 || file.getOriginalFilename() == null){
            log.warn("文件不能为空!");
            return false;
        }
        String suffix = file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf("."));
        try {

            //todo 判断整个文件是否已经上传过（秒传）[可优化，Redis缓存+数据库]
            if(isExistObject(BUCKET, md5 + suffix)){
                log.info("此整个文件已经上传过了");
                return true;
            }

            //初始化分片
            Boolean isInit = stringRedisTemplate.hasKey(REDIS_ALL_SHARD_COUNT_PREFIX + md5);
            if(isInit == null || !isInit){
                stringRedisTemplate.opsForValue().set(REDIS_ALL_SHARD_COUNT_PREFIX + md5,allShardNum.toString());
                log.info("分片初始化成功");
            }

            //判断分片是否上传过，没有上传过就上传（断点续传）
            Boolean isNotExit = stringRedisTemplate.opsForZSet().addIfAbsent(REDIS_SHARD_SET_PREFIX + md5, md5 + "_" + shardNum + suffix, shardNum);
            if(Boolean.FALSE.equals(isNotExit)){
                boolean existObject = isExistObject(BUCKET_TEMP, md5 + "_" + shardNum + suffix);
                if(existObject){
                    log.info("此分片已经上传过了");
                    return true;
                }
            }


            //上传分片
            InputStream inputStream = file.getInputStream();
            long size = file.getSize();
            boolean b = uploadFileShard(inputStream, size, md5, shardNum,suffix,false);

            //判断是否上传完毕
            Long length = stringRedisTemplate.opsForZSet().zCard(REDIS_SHARD_SET_PREFIX + md5);
            if(shardNum.equals(allShardNum-1) && Long.valueOf(allShardNum).equals(length)){
                log.info("任务已经完成，开始合并！");
                boolean c = mergeFileShard(md5, "", suffix,false);
                if(!c){
                    log.error("合并失败！");
                    return false;
                }
                String presignedObjectUrl = getObjectURL("",md5,suffix);
                log.info("合并完成！下载路径为：" + presignedObjectUrl);
            }
            return b;
        } catch (Exception e) {
            log.error("上传失败！",e);
            //清除Redis中当前的分片信息
            stringRedisTemplate.opsForZSet().remove(REDIS_SHARD_SET_PREFIX + md5, md5 + "_" + shardNum + suffix);
            //让前端重新上传一遍这个分片
            return false;
        }
    }

    /**
     * 多线程文件分片上传
     * 优点：传输速度快
     * 缺点：消耗服务器的资源极大，与前端不统一，前端显示传输完成
     *      实际上只是提交完成，后端可能并没有传输完成
     * @param minioFile 文件上传的参数
     * @return 返回上传结果
     */
    public boolean uploadFileByShardsMultiThread(MinioFile minioFile){
        //获取信息
        MultipartFile file = minioFile.getFile();
        String md5 = minioFile.getMd5File();
        Integer shardNum = minioFile.getShardNum();
        Integer allShardNum = minioFile.getAllShardNum();

        try {

            if(file == null || file.getSize() == 0 || file.getOriginalFilename() == null){
                log.warn("文件不能为空!");
                return false;
            }

            //todo 判断整个文件是否已经上传过（秒传）[可优化，利用Redis缓存+数据库]
            String suffix = file.getOriginalFilename().substring(file.getOriginalFilename().lastIndexOf("."));
            if(isExistObject(BUCKET, md5 + suffix)){
                log.info("此文件已经上传过了");
                return true;
            }

            //判断分片是否上传过，没有上传过就上传（断点续传）
            Boolean isNotExit = stringRedisTemplate.opsForZSet().addIfAbsent(REDIS_SHARD_SET_PREFIX + md5, md5 + "_" + shardNum + suffix, shardNum);
            if(Boolean.FALSE.equals(isNotExit)){
                boolean existObject = isExistObject(BUCKET_TEMP, md5 + "_" + shardNum + suffix);
                if(existObject){
                    log.info("此分片已经上传过了");
                    return true;
                }
            }

            //初始化分片
            Boolean isInit = stringRedisTemplate.hasKey(REDIS_AUTO_ADD_PREFIX + md5);
            if(isInit == null || !isInit){
                stringRedisTemplate.opsForValue().set(REDIS_AUTO_ADD_PREFIX + md5,"0");
                stringRedisTemplate.opsForValue().set(REDIS_ALL_SHARD_COUNT_PREFIX + md5,allShardNum.toString());
            }

            // 预上传分片
            InputStream inputStream = file.getInputStream();
            long size = file.getSize();

            // 多线程上传分片
            EXECUTOR_SERVICE.submit(()-> uploadObject(inputStream, size, md5, shardNum,suffix,5));

            //判断是否上传完毕
            Long length = stringRedisTemplate.opsForZSet().zCard(REDIS_SHARD_SET_PREFIX + md5);
            if(shardNum.equals(allShardNum-1) && Long.valueOf(allShardNum).equals(length)){
                EXECUTOR_SERVICE.submit(()-> {
                    try {
                        long l1 = System.currentTimeMillis();
                        String s = stringRedisTemplate.opsForValue().get(REDIS_AUTO_ADD_PREFIX + md5);
                        if(s == null) {
                            log.info(Thread.currentThread().getName() + "：分片还未进行初始化！");
                            return;
                        }
                        Integer t = Integer.parseInt(s);
                        while(!t.equals(allShardNum)){
                            log.info(Thread.currentThread().getName() + "：支线任务未完成，等待2秒！当前上传进度：" + t + "/" + allShardNum);
                            Thread.sleep(5000L);
                            s = stringRedisTemplate.opsForValue().get(REDIS_AUTO_ADD_PREFIX + md5);
                            if(s == null) {
                                log.info(Thread.currentThread().getName() + "：Redis存储错误！尝试直接合并！");
                                break;
                            }
                            t = Integer.parseInt(s);
                        }
                        long l2 = System.currentTimeMillis();

                        log.info(Thread.currentThread().getName() + "：任务已经完成，开始合并！");

                        boolean c;

                        c = mergeFileShard(md5, "", suffix,true);
                        if(!c){
                            log.info(Thread.currentThread().getName() + "：合并失败！");
                            return;
                        }

                        String objectUrl = getObjectURL("",md5,suffix);

                        log.info(Thread.currentThread().getName() + "：合并完成！下载路径为：" + objectUrl);
                        long l3 = System.currentTimeMillis();
                        log.info(Thread.currentThread().getName() + "：总结：等待分片上传完程总耗时：：" + (l2-l1)/1000 + " s，合并耗时：" + (l3-l2)/1000 + " s");
                    } catch (Exception e) {
                        log.info(Thread.currentThread().getName() + "：合并失败！",e);
                    }
                });
            }

            return true;
        } catch (Exception e) {
            log.error("服务器内部错误！",e);
            return false;
        }
    }


    /**
     * 普通的使用 minio 上传文件
     *
     * @param file     文件流
     * @param fileSize 文件名 大小
     * @param path     文件储存的路径（xxx/xxx/）
     * @param suffix   文件后缀
     * @param isAsync 是否异步上传
     * @return 文件的存储路径，支持浏览器的图片预览
     */
    public String ordinaryUploadFile(InputStream file, long fileSize, String path, String suffix, String contentType, Boolean isAsync) throws IOException {
        // 获取文件的hash值
        BufferedInputStream bis = new BufferedInputStream(file);
        bis.mark(Integer.MAX_VALUE);
        String md5 = DigestUtils.md5DigestAsHex(bis);
        String name = md5 + suffix;
        bis.reset(); // 重置文件流，以便后续的上传
        Runnable up = () -> {
            try {
                // 判断存不存在
                if(isExistObject(BUCKET, path + name)){
                    log.info("此文件已经上传过了");
                    return;
                }
                MINIO_CLIENT.putObject(
                        PutObjectArgs.builder()
                                .bucket(BUCKET)
                                .contentType(contentType)
                                .stream(bis, fileSize, -1)
                                .object(path + name)
                                .build());
            } catch (Exception e) {
                log.error("单文件上传失败",e);
                return;
            }
            log.info("单文件上传成功");
        };
        // 异步上传
        if(isAsync)  EXECUTOR_SERVICE.submit(up);
        // 同步上传
        else up.run();
        return HOST + "/" + BUCKET +  "/" + path + name;
    }

    /**
     * 通过后端生成临时的文件路径，上传文件（预签名分片上传）
     * 优点：几乎不会占用后端服务器的网络资源，多用于服务器比较 low ，带宽比较差的情况
     *      传输速度基本依靠用户的网络速度
     * 缺点：暂无（推荐）
     */
    public String uploadFileByURL(MinioFileByURL minioFileByURL){
        try {
            String md5File = minioFileByURL.getMd5File();
            String md5Shard = minioFileByURL.getMd5Shard();
            String suffix = minioFileByURL.getSuffix();
            Integer allShardsNumber = minioFileByURL.getAllShardsNumber();
            Integer shardNum = minioFileByURL.getShardNum();

            //判断整个文件是否已经上传过了（秒传）
            if(isExistObject(BUCKET, md5File + suffix)){
                log.info("此文件已经上传过了");
                return "all";
            }

            //判断分片是否上传过，没有上传过就上传（断点续传）
            stringRedisTemplate.opsForZSet().addIfAbsent(REDIS_SHARD_SET_PREFIX + md5File, md5Shard + suffix, shardNum);
            boolean existObject = isExistObject(BUCKET_TEMP, md5Shard + suffix);
            if(existObject){
                log.info("此分片已经上传过了");
                return "shard";
            }

            //生成临时的文件的文件夹
            buildBucket(BUCKET_TEMP);

            //初始化
            Boolean isInit = stringRedisTemplate.hasKey(REDIS_ALL_SHARD_COUNT_PREFIX + md5File);
            if(isInit == null || !isInit) {
                stringRedisTemplate.opsForValue().set(REDIS_ALL_SHARD_COUNT_PREFIX + md5File,String.valueOf(allShardsNumber));
            }

            long l1 = System.currentTimeMillis();
            //生成临时文件的上传路径
            String url = MINIO_CLIENT.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .bucket(BUCKET_TEMP)
                    .object( md5Shard + suffix)
                    .method(Method.PUT) //设置预设签名
                    .expiry(30, TimeUnit.MINUTES) //设置预设签名的有效期，半个小时
                    .build());

            log.info("URL: {}，【耗时：{} s】",md5Shard + suffix,(System.currentTimeMillis() - l1)/1000);
            return url;
        } catch (Exception e) {
            log.error("生成URL传输失败",e);
        }
        return null;
    }

    /**
     * 合并，通过url上传的文件（预签名合并）
     *
     * @param md5File  整个文件的 md5
     * @param suffix   文件后缀
     * @param fileName 文件名
     * @param times    失败重试的次数
     */
    public boolean mergeFileByURL(String md5File, String suffix, String fileName, Integer times){
        log.info("开始合并文件！");
        String s = stringRedisTemplate.opsForValue().get(REDIS_ALL_SHARD_COUNT_PREFIX + md5File);
        Set<String> fileNames = stringRedisTemplate.opsForZSet().range(REDIS_SHARD_SET_PREFIX + md5File, 0, -1);
        //判断整个文件是否已经上传过了
        if(isExistObject(BUCKET, md5File + suffix)){
            log.info("此文件已经上传过了");
            return true;
        }

        //判断是否存在
        if(fileNames == null || fileNames.isEmpty() || s == null){
            log.warn("不存在的分片不支持合并");
            return false;
        }

        if(Integer.parseInt(s) != fileNames.size()){
            log.warn("分片还未上传完成");
            return false;
        }

        List<ComposeSource> sources = new ArrayList<>();
        List<DeleteObject> objects = new ArrayList<>();
        fileNames.forEach((FName)->{
            sources.add(ComposeSource.builder()
                    .bucket(BUCKET_TEMP)
                    .object(FName)
                    .build());
            objects.add(new DeleteObject(FName));
        });

        try{
            //如果只有一个分片，就直接复制
            if(sources.size() == 1){
                //获取复制对象
                String name = sources.get(0).object();
                CopySource copyObject = CopySource.builder().bucket(BUCKET_TEMP).object(name).build();
                MINIO_CLIENT.copyObject(CopyObjectArgs.builder()
                                  .source(copyObject)
                                  .bucket(BUCKET)
                                  .object(md5File + suffix)
                                  // 附加信息，有数据库的参与，可以不加
                                  //.metadataDirective(Directive.REPLACE)
                                  //.userMetadata(Collections.singletonMap("file_name",fileName + " (" + md5File + ")"))
                        .build());
            } else {
                //如果分片数大于1，就合并
                MINIO_CLIENT.composeObject(ComposeObjectArgs.builder()
                                .sources(sources)
                                .bucket(BUCKET)
                                .object(md5File + suffix)
                                // 附加信息，有数据库的参与，可以不加
                                //.userMetadata(Collections.singletonMap("file_name",fileName + " (" + md5File + ")"))
                        .build());
            }
            log.info("URL: 合并成功，下载路径为：{}",getObjectURL("",md5File,suffix));
        } catch (Exception e){
            if(times <= 0){
                return false;
            }
            log.error("合并失败，等待5秒后，第 {} 次重试",times);
            try {
                Thread.sleep(5000L);
            } catch (InterruptedException ex) {
                log.error("等待失败，直接开始重试，第 {} 次重试",times);
            }
            mergeFileByURL(md5File, suffix, fileName, --times);
        }

        //删除临时桶中的文件
        deleteFile(objects);

        //删除Redis中的数据
        stringRedisTemplate.delete(REDIS_SHARD_SET_PREFIX + md5File);
        stringRedisTemplate.delete(REDIS_ALL_SHARD_COUNT_PREFIX + md5File);
        return true;
    }

    /**
     * 上传分片
     *
     * @param fileShard 分片流
     * @param fileSize 分片大小
     * @param md5 文件的md5值（未分片文件(原文件)的md5，每个分片的这个md5参数应该相同）
     * @param shardNum 分片的编号（从 0 开始）
     * @param suffix 分片文件的后缀
     * @throws Exception 异常，暂时不处理，直接抛出异常，可以由全局异常处理器处理
     */
    private boolean uploadFileShard(InputStream fileShard, long fileSize, String md5, Integer shardNum, String suffix,boolean isMany) throws Exception{

        //判断临时文件桶是否存在，不存在就创建
        buildBucket(BUCKET_TEMP);

        long l1 = System.currentTimeMillis();

        // 上传分片
        MINIO_CLIENT.putObject(PutObjectArgs.builder()
                .bucket(BUCKET_TEMP)
                .contentType("application/octet-stream")
                .stream(fileShard, fileSize, -1)
                .object(md5 + "_" + shardNum + suffix)
                .build());

        if(isMany){
            // 上传成功，增加记录数，避免多线程修改错误，因此这里用单线程池单独修改统一处理（多线程时启用，单线程时关闭）
            EXECUTOR_SERVICE.submit(()->{
                stringRedisTemplate.opsForValue().increment(REDIS_AUTO_ADD_PREFIX + md5);
            });
        }
        // 上传成功，向Redis中添加一条记录
        stringRedisTemplate.opsForZSet().addIfAbsent(REDIS_SHARD_SET_PREFIX + md5,md5 + "_" + shardNum + suffix,shardNum);

        long l2 = System.currentTimeMillis();
        log.info(Thread.currentThread().getName() + "：分片"+ md5 + "_" + shardNum +"上传成功，【耗时："+(l2-l1)/1000+"s】");
        return true;
    }

    /**
     * 合并分片
     * @param md5 文件的md5值
     * @param path 合并后文件储存的路径，在默认的顶层桶中创建（xxx/xxx/）
     * @param suffix 文件后缀
     * @throws Exception 异常，暂时不处理，直接抛出异常，可以由全局异常处理器处理
     */
    private boolean mergeFileShard(String md5,String path,String suffix,boolean isMany) throws Exception{

        String s = stringRedisTemplate.opsForValue().get(REDIS_ALL_SHARD_COUNT_PREFIX + md5);
        if(s == null){
            log.info(Thread.currentThread().getName() + "：没有初始化分片");
            return false;
        }

        //判断临时文件桶是否存在，不存在就创建
        buildBucket(BUCKET);

        int all = Integer.parseInt(s);

        // 合并分片
        List<ComposeSource> sources = new ArrayList<>();
        // 为合并成功后，删除临时桶中分片，做准备
        List<DeleteObject> objects = new ArrayList<>();

        for(int i = 0;i < all;i++){
            //合并分片资源
            sources.add(ComposeSource.builder()
                    .bucket(BUCKET_TEMP)
                    .object(md5 + "_" + i + suffix)
                    .build());

            //删除对象资源
            objects.add(new DeleteObject(md5 + "_" + i + suffix));
        }

        // 合并分片
        MINIO_CLIENT.composeObject(ComposeObjectArgs.builder()
                        .bucket(BUCKET)
                        .sources(sources)
                        .object(path + md5 + suffix)
                .build());

        log.info(Thread.currentThread().getName() + "：分片合并成功");

        //删除临时分片
        deleteFile(objects);

        if(isMany){
            stringRedisTemplate.delete(REDIS_AUTO_ADD_PREFIX + md5);
        }

        // 合并成功，删除redis中分片记录数
        stringRedisTemplate.delete(REDIS_ALL_SHARD_COUNT_PREFIX + md5);
        //删除Redis中的zset记录
        stringRedisTemplate.delete(REDIS_SHARD_SET_PREFIX + md5);

        log.info(Thread.currentThread().getName() + "：临时分片删除成功");
        return true;
    }

    /**
     * 获取下载链接
     * @param path 文件的存储路径 xxx/xxx/
     * @param name 文件名
     * @param suffix 文件后缀
     * @return 下载链接
     */
    public String getObjectURL(String path,String name,String suffix){
        try {
            return MINIO_CLIENT.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .object(path + name + suffix)
                    .bucket(BUCKET)
                    .method(Method.GET)
                    .expiry(1, TimeUnit.DAYS) //有效期为1天
                    .build());
        } catch (Exception e){
            log.error(Thread.currentThread().getName() + "：获取下载链接失败!",e);
        }
        return null;
    }

    /**
     * 上传文件，如果失败，递归调用，尝试重新上传
     * 根据 times ---> 如果连接上传失败，尝试重新上传 times 次
     */
    private void uploadObject(InputStream inputStream, long size, String md5, Integer shardNum, String suffix,int times){
        try {
            uploadFileShard(inputStream, size, md5, shardNum, suffix,true);
        } catch (Exception e) {
            if(times <= 0){
                log.error(Thread.currentThread().getName() + "：分片上传失败！不再进行尝试上传",e);
                //将当前的分片索引重新加入到队列中，保证已上传的分片可以正常合并，还可以有其他处理
                EXECUTOR_SERVICE.submit(()->{
                    stringRedisTemplate.opsForValue().increment(REDIS_AUTO_ADD_PREFIX + md5);
                });
                return;
            }
            log.error(Thread.currentThread().getName() + "：分片上传失败！等待5秒后，继续尝试。",e);
            try {
                Thread.sleep(5000);
            } catch (InterruptedException ex) {
                log.warn("uploadObject 线程休眠失败，直接开启时下一次尝试。");
            }
            uploadObject(inputStream, size, md5, shardNum, suffix,--times);
        }
    }

    /**
     * 创建桶
     * @param bucketName 桶名
     * @throws Exception 异常，暂时不处理
     */
    private static void buildBucket(String bucketName) throws Exception {
        boolean isExist = MINIO_CLIENT.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if(!isExist){
            try{
                MINIO_CLIENT.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
            } catch (Exception e) {
                log.warn(Thread.currentThread().getName() + "：桶创建失败：" + e.getMessage());
            }
        }
    }

    /**
     * 删除文件
     *
     * @param objects 文件对象集合
     */
    private void deleteFile(List<DeleteObject> objects){
        // 删除临时桶中的分片
        Iterable<Result<DeleteError>> results = MINIO_CLIENT.removeObjects(RemoveObjectsArgs.builder()
                .bucket(MinioFileUtil.BUCKET_TEMP)
                .objects(objects)
                .build());
        try{
            // 打印错误信息，必须要遍历才能真正的删除，如果不遍历返回值，就不会删除桶中的文件
            for (Result<DeleteError> result : results) {
                DeleteError error = result.get();
                log.error("Error in deleting object " + error.objectName() + "; " + error.message());
            }
        } catch (Exception e){
            log.warn("删除临时桶中的文件错误！");
        }

        // 合并成功，尝试删除临时文件桶
        try {
            MINIO_CLIENT.removeBucket(RemoveBucketArgs.builder().bucket(MinioFileUtil.BUCKET_TEMP).build());
            log.info(Thread.currentThread().getName() + "：删除临时文件桶成功！");
        } catch (Exception e) {
            log.warn(Thread.currentThread().getName() + "：删除临时文件桶失败，桶中可能还有临时文件！");
        }
    }

    /**
     * 判断指定桶中的文件是否存在
     * @param bucketName 桶名
     * @param objectName 对象名
     * @return true 存在，false 不存在
     */
    private boolean isExistObject(String bucketName,String objectName){
        try{
            MINIO_CLIENT.statObject(StatObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .build());
        } catch (Exception e){
            return false;
        }
        return true;
    }


    @Data
    public static class MinioFile {

        private MultipartFile file;

        // 整个文件的 md5
        private String md5File;

        private Integer allShardNum;

        private Integer shardNum;
    }

    @Data
    public static class MinioFileByURL {

        // 整个文件的 md5
        private String md5File;

        // 分片文件的 md5
        private String md5Shard;

        private String suffix;

        private Integer allShardsNumber;

        private Integer shardNum;
    }
}

