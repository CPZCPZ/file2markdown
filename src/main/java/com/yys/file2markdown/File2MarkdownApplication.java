package com.yys.file2markdown;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class File2MarkdownApplication {

    public static void main(String[] args) {
        SpringApplication.run(File2MarkdownApplication.class, args);
    }
}

