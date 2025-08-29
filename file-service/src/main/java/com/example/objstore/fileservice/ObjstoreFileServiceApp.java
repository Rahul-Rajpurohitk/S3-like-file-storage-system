package com.example.objstore.fileservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ObjstoreFileServiceApp {
  public static void main(String[] args) {
    SpringApplication.run(ObjstoreFileServiceApp.class, args);
  }
}
