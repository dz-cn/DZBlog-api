package dz.cn.controller;

import dz.cn.annotation.AutoLog;
import dz.cn.annotation.QPSLimit;
import dz.cn.service.CategoryService;
import dz.cn.util.Result;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
public class CategoryController {

    @Resource
    private CategoryService categoryService;

    @AutoLog
    @QPSLimit
    @GetMapping("/getAllCategory")
    public Result<?> getAllCategory(){
        return categoryService.getAllCategory();
    }


    @AutoLog
    @QPSLimit
    @GetMapping("/getPostByCategory")
    public Result<?> getPostByCategory(Integer pageNum, Integer pageSize, String[] categoryId){
        if(pageNum == null || pageSize == null || pageNum < 1 || pageSize < 1)
            return Result.BAD_REQUEST;
        List<Long> ids = null;
        if(categoryId != null && categoryId.length != 0) {
            try {
                ids = new ArrayList<>();
                for(String s : categoryId) {
                    ids.add(Long.parseLong(s));
                }
            } catch (Exception e) {
                return Result.BAD_REQUEST;
            }
        }
        return categoryService.getPostByCategory(pageNum,pageSize,ids);
    }
}
