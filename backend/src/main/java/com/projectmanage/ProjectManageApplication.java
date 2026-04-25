package com.projectmanage;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 软件测试用例管理平台 启动类
 */
@SpringBootApplication
@MapperScan("com.projectmanage.mapper")
public class ProjectManageApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProjectManageApplication.class, args);
    }
}
