package dz.cn.util;

import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * ClassName:RedisCacheUtil
 * Description:
 * 手动封装的 Redis 缓存
 * 特点：
 *    1. 通过储存空值，解决缓存穿透问题
 *    2. 通过互斥锁，解决缓存击穿问题
 * 对外暴露的方法：
 *    1. queryToObjectByString: 使用Redis的String类型，返回值为 T 类型
 *    2. queryToListByString: 使用Redis的String类型，返回值为 List<T>
 *    3. queryToObjectByHash: 使用Redis的Hash类型，返回值为 T 类型
 *    4. queryToListByHash: 使用Redis的Hash类型，返回值为 List<T>
 *    5. queryBigObjectByString : 使用Redis的String类型，使用List分片技术，将大数据进行分片，将分片数据存储在redis中
 *    6. queryBigStringByChunks: 使用Redis的String类型，使用List分片技术，将数据进行分片，并通过分片索引获取
 * @Author:独酌
 * @Create:2024/11/24 20:50
 */
@Slf4j
@Component
public class RedisCacheUtil {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    //缓存击穿时，空数据的过期时间，尽量短，取平衡
    private static final Long CACHE_NULL_TTL = 1L;

    //缓存击穿的过期时间的单位
    private static final TimeUnit CACHE_NULL_TTL_TIME_UNIT = TimeUnit.MINUTES;

    //互斥锁 Redis 中储存的前缀
    private static final String LOCK_KEY = "RedisCacheLock: ";

    // 默认重试次数
    private static final Integer RETRY_COUNT = 3;

    // 存储锁每次的重试时间
    private static final ConcurrentHashMap<String,Long> sleepTime = new ConcurrentHashMap<>();


    /**
     * @param keyPrefix 键的前缀
     * @param keyValue 查询键值
     * @param type 返回值类型的 Class 对象
     * @param dbFallback 数据库中根据 id 的查询逻辑
     * @param time 当缓存中不存在时，将存入 redis ，设置过期时间
     * @param unit 时间的单位
     * @param <R> 返回值类型
     * @param <ID> 根据数据库查询的 id 的类型
     * @return 返回值类型为：type
     */
    public <R,ID> R queryToObjectByString(String keyPrefix, ID keyValue, Class<R> type, Supplier<R> dbFallback,Long time,TimeUnit unit,Integer retryCount){
        String key = keyPrefix + keyValue;
        int tc = 0;
        // 注意：tc == retryCount | ++tc <= retryCount 这里不是笔误，而是故意这样，
        // 为了保证获取锁 retryCount 次，获取缓存 retryCount + 1 次，也就是在最后的
        // 一次等待后，再最后尝试从缓存中获取一次。
        while (tc == retryCount | ++tc <= retryCount) {
            //1、从 redis 中查询数据缓存
            String json = stringRedisTemplate.opsForValue().get(key);

            //2、判断是否存在
            if(json != null && !json.isEmpty()) {
                //3、存在，直接返回
                return JSON.parseObject(json,type);
            }

            //3、判断命中的是空值（可能是 null 或 ""[空字符串]，null不需要处理，空字符串返回null）
            //【防止 Redis 缓存 <穿透-1> 】
            if(json != null) {
                return null;
            }

            //4.2、如果 redis 中不存在，则从数据库中查询
            //这里加锁，保证只有一个线程访问数据库，防止由于key失效导致大量请求到达数据库
            // tc <= retryCount 如果为 false，说明已经进行了最后一次的缓存尝试而没有获取到数据
            // 那么直接跳出，从数据库中获取
            if(tc <= retryCount && acquireLock(key)) {
                try {
                    // 休眠 15 秒，再次尝试获取数据
                    long sleepTime = getSleepTime(key, tc);
                    log.info(sleepTime + " 毫秒后再次尝试获取锁");
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    log.error("RedisCacheUtil.queryToObjectByString() 获取锁失败，在进行等待时被打断");
                    releaseLock(key);
                    return null;
                }
            } else {
                break;
            }
        }

        // 记录开始时间
        long l1 = System.currentTimeMillis();
        R res = dbFallback.get();

        //5、数据库中还不存在，向 redis 中存入空值
        //【防止 Redis 缓存 <穿透-2> 】
        if(res == null){
            stringRedisTemplate.opsForValue().set(key,"",CACHE_NULL_TTL,CACHE_NULL_TTL_TIME_UNIT);
            return null;
        }

        //6、如果存在，向 redis 中储存
        this.set(key,res,time,unit);

        // 记录结束时间
        long l2 = System.currentTimeMillis();
        // 更新下一次的加锁等待时间
        setSleepTime(key,l2 - l1);

        //7、解锁
        releaseLock(key);

        return res;
    }

    /**
     * @param keyPrefix 键的前缀
     * @param keyValue 查询键的值
     * @param type 返回值类型的 Class 对象即：List<type> 集合中，每个元素的类型
     * @param dbFallback 数据库中根据 id 的查询逻辑
     * @param time 当缓存中不存在时，将存入 redis ，设置过期时间
     * @param unit 时间的单位
     * @param <R> 返回值类型
     * @param <ID> 根据数据库查询的 id 的类型
     * @return 返回值类型为：List<type>
     */
    public <R,ID> List<R> queryToListByString(String keyPrefix, ID keyValue, Class<R> type, ListSupplier<R> dbFallback, Long time, TimeUnit unit, Integer retryCount){
        String key = keyPrefix + keyValue;
        int tc = 0;
        while (tc == retryCount | ++tc <= retryCount) {
            //1、从 redis 中查询数据缓存
            String json = stringRedisTemplate.opsForValue().get(key);

            //2、判断是否存在
            if(json != null && !json.isEmpty()){
                //3、存在，直接返回
                return JSON.parseArray(json,type);
            }

            //3、判断命中的是空值（可能是 null 或 ""[空字符串]，null不需要处理，空字符串返回null）
            //【防止 Redis 缓存 <穿透-1> 】
            if(json != null){
                return null;
            }

            //4.2、如果redis中不存在，根据id从数据库中查询
            // 这里加锁，保证只有一个线程访问数据库，防止由于key失效导致大量请求到达数据库
            if(tc <= retryCount && acquireLock(key)) {
                try {
                    // 休眠 15 秒，再次尝试获取数据
                    long sleepTime = getSleepTime(key, tc);
                    log.info(sleepTime + " 毫秒后再次尝试获取锁");
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    log.error("RedisCacheUtil.queryToListByString() 获取锁失败，在进行等待时被打断");
                    releaseLock(key);
                    return null;
                }
            } else {
                break;
            }
        }


        long l1 = System.currentTimeMillis();
        List<R> res = dbFallback.get();

        //5、数据库中还不存在，向 redis 中存入空值
        //【防止 Redis 缓存 <穿透-2> 】
        if(res == null){
            stringRedisTemplate.opsForValue().set(key,"",CACHE_NULL_TTL,CACHE_NULL_TTL_TIME_UNIT);
            return null;
        }

        //6、如果存在，向 redis 中储存
        this.set(key,res,time,unit);

        long l2 = System.currentTimeMillis();
        setSleepTime(key,l2 - l1);

        //7、解锁
        releaseLock(key);

        return res;
    }


    /**
     * @param keyPrefix key前缀
     * @param majorValue   主键 --> 整个 Hash 的键
     * @param minorValue   次键 --> Hash 中的键
     * @param type 返回值类型的 Class 对象
     * @param dbFallback 数据库中根据 majorId 的查询逻辑
     * @param time 当缓存中不存在时，将存入 redis ，设置过期时间
     * @param unit 时间的单位
     * @param <R> 返回值类型
     * @param <MID> 根据数据库查询的 id 的类型 【主id】
     * @param <SID> 根据Redis中的 id 的类型 【次id】
     * @return type
     */
    public <R,MID,SID> R queryToObjectByHash(String keyPrefix, MID majorValue, SID minorValue, Class<R> type, Supplier<R> dbFallback, Long time, TimeUnit unit, Integer retryCount){
        String key = keyPrefix + majorValue;
        int tc = 0;
        while (tc == retryCount | ++tc <= retryCount) {
            //1、从 redis 中查询数据缓存
            String json = (String) stringRedisTemplate.opsForHash().get(key,minorValue);

            //2、判断是否存在
            if(json != null && !json.isEmpty()){
                //3、存在，直接返回
                return JSON.parseObject(json,type);
            }

            //3、判断命中的是空值（可能是 null 或 ""[空字符串]，null不需要处理，空字符串返回null）
            //【防止 Redis 缓存 <穿透-1> 】
            if(json != null){
                return null;
            }

            //4.2、如果redis中不存在，根据majorId和minorId的查找代码片段
            // 这里加锁，保证只有一个线程访问数据库，防止由于key失效导致大量请求到达数据库
            if(tc <= retryCount && acquireLock(key)) {
                try {
                    // 休眠 15 秒，再次尝试获取数据
                    long sleepTime = getSleepTime(key, tc);
                    log.info(sleepTime + " 毫秒后再次尝试获取锁");
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    log.error("RedisCacheUtil.queryToObjectByHash() 获取锁失败，在进行等待时被打断");
                    releaseLock(key);
                    return null;
                }
            } else {
                break;
            }
        }


        long l1 = System.currentTimeMillis();
        R res = dbFallback.get();


        //5、数据库中还不存在，向 redis 中存入空值
        //【防止 Redis 缓存 <穿透-2> 】
        if(res == null) {
            //为这个key设置一个空值
            stringRedisTemplate.opsForHash().put(key,minorValue,"");
            //设置过期时间，并为整个hash重新设置一个较短的过期时间
            stringRedisTemplate.expire(key,CACHE_NULL_TTL,CACHE_NULL_TTL_TIME_UNIT);
            return null;
        }

        //6、如果存在，向 redis 中储存
        stringRedisTemplate.opsForHash().put(key,minorValue,JSON.toJSONString(res));

        //7、设置过期时间
        stringRedisTemplate.expire(key,time,unit);

        long l2 = System.currentTimeMillis();
        setSleepTime(key,l2 - l1);

        //7、解锁
        releaseLock(key);

        return res;
    }

    /**
     * @param keyPrefix 主键的前缀
     * @param majorValue   主键 --> 整个 Hash 的键
     * @param minorValue   次键 --> Hash 中的键
     * @param type 返回值类型的 Class 对象
     * @param dbFallback 数据库中根据 majorId 的查询逻辑
     * @param time 当缓存中不存在时，将存入 redis ，设置过期时间
     * @param unit 时间的单位
     * @param <R> 返回值类型
     * @param <MID> 根据数据库查询的 id 的类型 【主id】
     * @param <SID> 根据Redis中的 id 的类型 【次id】
     * @return List<type>
     */
    public <R,MID,SID> List<R> queryToListByHash(String keyPrefix, MID majorValue, SID minorValue, Class<R> type, ListSupplier<R> dbFallback, Long time, TimeUnit unit, Integer retryCount){
        String key = keyPrefix + majorValue;
        int tc = 0;
        while (tc == retryCount | ++tc <= retryCount) {
            //1、从 redis 中查询数据缓存
            String json = (String) stringRedisTemplate.opsForHash().get(key,minorValue);

            //2、判断是否存在
            if(json != null && !json.isEmpty()){
                //3、存在，直接返回
                return JSON.parseArray(json,type);
            }

            //3、判断命中的是空值（可能是 null 或 ""[空字符串]，null不需要处理，空字符串返回null）
            //【防止 Redis 缓存 <穿透-1> 】
            if(json != null){
                return null;
            }

            //4.2、如果redis中不存在，根据majorId和minorId的查找代码片段
            // 这里加锁，保证只有一个线程访问数据库，防止由于key失效导致大量请求到达数据库
            if(tc <= retryCount && acquireLock(key)) {
                try {
                    // 休眠 15 秒，再次尝试获取数据
                    long sleepTime = getSleepTime(key, tc);
                    log.info(sleepTime + " 毫秒后再次尝试获取锁");
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    log.error("RedisCacheUtil.queryToListByHash() 获取锁失败，在进行等待时被打断");
                    releaseLock(key);
                    return null;
                }
            } else {
                break;
            }
        }

        long l1 = System.currentTimeMillis();
        List<R> res = dbFallback.get();


        //5、数据库中还不存在，向 redis 中存入空值
        //【防止 Redis 缓存 <穿透-2> 】
        if(res == null || res.isEmpty()){
            //为这个key设置一个空值
            stringRedisTemplate.opsForHash().put(key,minorValue,"");
            //设置过期时间，并为整个hash重新设置一个较短的过期时间
            stringRedisTemplate.expire(key,CACHE_NULL_TTL,CACHE_NULL_TTL_TIME_UNIT);
            return null;
        }

        //6、如果存在，向 redis 中储存
        stringRedisTemplate.opsForHash().put(key,minorValue,JSON.toJSONString(res));

        //7、设置过期时间
        stringRedisTemplate.expire(key,time,unit);

        long l2 = System.currentTimeMillis();
        setSleepTime(key,l2 - l1);

        //7、解锁
        releaseLock(key);

        return res;
    }

    /**
     *
     * @param keyPrefix key前缀
     * @param keyValue   主键
     * @param type 返回值类型的 Class 对象
     * @param dbFallback 数据库中根据 keyValue 的查询逻辑
     * @param time 当缓存中不存在时，将存入 redis ，设置过期时间
     * @param unit 时间单位
     * @param retryCount 重试次数
     * @return  R
     * @param <R> 返回值类型
     * @param <ID> 根据数据库查询的 id 的类型
     */
    public <R,ID> R queryBigObjectByString(String keyPrefix, ID keyValue, Class<R> type, Supplier<R> dbFallback,Long time,TimeUnit unit,Integer retryCount){
        // 1、从 redis 中查询数据缓存
        String key = keyPrefix + keyValue;
        int tc = 0;
        while (tc == retryCount | ++tc <= retryCount) {
            List<String> list = stringRedisTemplate.opsForList().range(key, 0, -1);

            // 2、判断是否存在
            if(list != null && !list.isEmpty() && !Objects.equals(list.get(0), "")){
                StringBuilder sb = new StringBuilder();
                list.forEach(sb::append);
                return JSON.parseObject(sb.toString(),type);
            }

            // 3、判断命中的是空值（可能是 null 或 ""[空字符串]，null不需要处理，空字符串返回null）
            if(list != null && !list.isEmpty() && Objects.equals(list.get(0), "")){
                return null;
            }

            //4.2、如果redis中不存在，根据majorId和minorId的查找代码片段
            if(tc <= retryCount && acquireLock(key)) {
                try {
                    // 休眠 15 秒，再次尝试获取数据
                    long sleepTime = getSleepTime(key, tc);
                    log.info(sleepTime + " 毫秒后再次尝试获取锁");
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    log.error("RedisCacheUtil.queryToBigObjectByString() 获取锁失败，在进行等待时被打断");
                    releaseLock(key);
                    return null;
                }
            } else {
                break;
            }
        }


        long l1 = System.currentTimeMillis();
        R res = dbFallback.get();

        //5、数据库中还不存在，向 redis 中存入空值
        //【防止 Redis 缓存 <穿透-2> 】
        if(res == null){
            stringRedisTemplate.opsForList().set(key,0, "");
            stringRedisTemplate.expire(key,CACHE_NULL_TTL,CACHE_NULL_TTL_TIME_UNIT);
            return null;
        }

        //6、如果存在，向 redis 中储存，并设置过期时间
        String bigJson = JSON.toJSONString(res);
        List<String> bigJsonList = new ArrayList<>();
        // 1. 将字符串转换为字节数组（关键：避免直接截取字符串乱码）
        byte[] inputBytes = bigJson.getBytes(StandardCharsets.UTF_8);
        int totalLength = inputBytes.length;

        // 2. 循环截取字节数组
        int chunkSize = 1024;
        for (int i = 0; i < totalLength; i += chunkSize) {
            // 计算当前切片的结束索引（避免越界）
            int endIndex = Math.min(i + chunkSize, totalLength);
            // 截取子字节数组
            byte[] chunkBytes = new byte[endIndex - i];
            System.arraycopy(inputBytes, i, chunkBytes, 0, endIndex - i);
            // 3. 将子字节数组转回字符串
            bigJsonList.add(new String(chunkBytes, StandardCharsets.UTF_8));
        }

        stringRedisTemplate.opsForList().rightPushAll(key,bigJsonList);
        stringRedisTemplate.expire(key,time,unit);

        long l2 = System.currentTimeMillis();
        setSleepTime(key,l2 - l1);

        //7、解锁
        releaseLock(key);

        return res;
    }


    /**
     * 获取大对象分片，仅支持String类型的分片获取
     * @param keyPrefix key前缀
     * @param keyValue   主键
     * @param dbFallback 数据库中根据 keyValue 的查询逻辑
     * @param time 当缓存中不存在时，将存入 redis ，设置过期时间
     * @param unit 时间单位
     * @param retryCount 重试次数
     * @param chunkId 分片id
     * @return  String 类型字符串
     * @param <ID> 根据数据库查询的 id 的类型
     */
    public <ID> String queryBigStringByChunks(String keyPrefix, ID keyValue, Supplier<String> dbFallback,Long time,TimeUnit unit,Integer retryCount,Integer chunkId,int chunkSize) {
        // 1、从 redis 中查询数据缓存
        String key = keyPrefix + keyValue;

        Long listLength = stringRedisTemplate.opsForList().size(key);
        listLength = listLength == null ? 0 : listLength;
        if(listLength != 0 && chunkId >= listLength) return null;

        long l1 = System.currentTimeMillis();
        try {
            int tc = 0;
            while (tc == retryCount | ++tc <= retryCount) {
                // 读取 byte[]
                List<byte[]> list = stringRedisTemplate.execute((RedisCallback<List<byte[]>>) connection -> {
                    byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
                    return connection.lRange(keyBytes, chunkId, chunkId);
                });

                if (list != null && !list.isEmpty()) {
                    // 判断是否是空值标记 (假设我们用一个空的 byte[] 来标记空值)
                    if (list.size() == 1 && list.get(0).length == 0) {
                        return null;
                    }

                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    for (byte[] compressedChunk : list) {
                        // 现在 compressedChunk 是原始的、未损坏的压缩 byte[]
                        byte[] decompressedChunk = decompress(compressedChunk);
                        baos.write(decompressedChunk);
                    }
                    return baos.toString(StandardCharsets.UTF_8);
                }

                //4.2、如果redis中不存在，根据majorId和minorId的查找代码片段
                if(tc <= retryCount && acquireLock(key)) {
                    // 休眠 15 秒，再次尝试获取数据
                    long sleepTime = getSleepTime(key, tc);
                    log.info(sleepTime + " 毫秒后再次尝试获取锁");
                    Thread.sleep(sleepTime);
                } else {
                    break;
                }
            }

            String res = dbFallback.get();

            //5、数据库中还不存在，向 redis 中存入空值
            //【防止 Redis 缓存 <穿透-2> 】
            if(res == null){
                stringRedisTemplate.opsForList().leftPush(key, "");
                stringRedisTemplate.expire(key,CACHE_NULL_TTL,CACHE_NULL_TTL_TIME_UNIT);
                return null;
            }

            //6、如果存在，向 redis 中储存，并设置过期时间
            List<byte[]> chunks = new ArrayList<>();
            // 1. 将字符串转换为字节数组（关键：避免直接截取字符串乱码）
            byte[] inputBytes = res.getBytes(StandardCharsets.UTF_8);
            int totalLength = inputBytes.length;

            // 2. 循环截取字节数组
            for (int i = 0;i < totalLength; i += chunkSize) {
                // 计算当前切片的结束索引（避免越界）
                int endIndex = Math.min(i + chunkSize, totalLength);
                // 截取子字节数组
                byte[] chunkBytes = new byte[endIndex - i];
                System.arraycopy(inputBytes, i, chunkBytes, 0, endIndex - i);
                // 3. 将子字节数组转回字符串
                chunks.add(compress(chunkBytes));
            }

            // 使用管道批量操作
            stringRedisTemplate.executePipelined((RedisCallback<Void>) connection -> {
                for (byte[] chunk : chunks) {
                    connection.rPush(key.getBytes(StandardCharsets.UTF_8), chunk);
                }
                connection.expire(key.getBytes(StandardCharsets.UTF_8), unit.toSeconds(time));
                return null;
            });
            return new String(decompress(chunks.get(chunkId)),StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("RedisCacheUtil.queryToBigObjectByString() 失败");
            return null;
        } finally {
            long l2 = System.currentTimeMillis();
            setSleepTime(key,l2 - l1);
            releaseLock(key);
        }
    }

    /**
     * 更新缓存
     * @param key 缓存的 key
     */
    public void deleteCache(String... key) {
        stringRedisTemplate.delete(Arrays.asList(key));
    }

    /**
     * 压缩字节数组
     * @param content 字节数组
     * @return 压缩后的字节数组
     * @throws IOException 压缩失败
     */
    private static byte[] compress(byte[]  content) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(content);
        }
        return out.toByteArray();
    }

    /**
     * 解压字节数组
     * @param compressedData 压缩的字节数组
     * @return 解压后的字节数组
     * @throws IOException 解压失败
     */
    private static byte[] decompress(byte[] compressedData) throws IOException {
        ByteArrayInputStream in = new ByteArrayInputStream(compressedData);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPInputStream gzip = new GZIPInputStream(in)) {
            byte[] buffer = new byte[1024];
            int len;
            while ((len = gzip.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
        }
        return out.toByteArray();
    }

    /**
     * 缓存有实际的过期时间
     * @param key 键
     * @param value 值
     * @param time 过时间
     * @param unit 时间单位
     */
    private void set(String key, Object value, Long time, TimeUnit unit){
        stringRedisTemplate.opsForValue().set(key, JSON.toJSONString(value),time,unit);
    }

    /**
     * 利用Redis的性质加锁
     * @return
     * true 加锁失败，进入重试逻辑
     * false 加锁成功，不进入重试逻辑
     */
    private boolean acquireLock(String lockKey) {
        //setIfAbsent() ：String的一个方法，如果key不存在，则设置value，返回true；
        //               如果key已经存在，则不做任何操作，返回false。
        return Boolean.FALSE.equals(
                stringRedisTemplate.opsForValue()
                        .setIfAbsent(
                                LOCK_KEY + lockKey,
                                "value",
                                1L,
                                TimeUnit.MINUTES
                        )
        );
    }

    /**
     * 解锁
     */
    private void releaseLock(String lockKey){
        stringRedisTemplate.delete(LOCK_KEY + lockKey);
    }

    /**
     * 获取休眠时间
     * @param key 键
     * @param retryCount 重试次数
     * @return 休眠时间
     */
    private long getSleepTime(String key, int retryCount) {
        return sleepTime.getOrDefault(key,0L) + (350L * retryCount);
    }

    /**
     * 设置休眠时间
     * @param key 键
     * @param newTime 新的休眠时间
     */
    private void setSleepTime(String key,long newTime) {
        sleepTime.compute(key, (k, oldTime) -> {
            if (oldTime == null) {
                oldTime = 1000L;
            }
            return (long)(oldTime * 0.75 + newTime * 0.25);
        });
    }

    /**
     * 对外暴露的List的函数时消费接口
     * @param <R>
     */
    @FunctionalInterface
    public interface ListSupplier<R> {
        List<R> get();
    }
}
