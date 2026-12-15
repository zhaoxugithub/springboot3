package com.atguigu.boot.bean3;

import java.util.ServiceLoader;

public class Main {

    public static void main(String[] args) {
        // 会加载
        // boot3-01-demo/src/main/resources/META-INF/services/com.atguigu.boot.bean3.IShout
        ServiceLoader<IShout> shouts = ServiceLoader.load(IShout.class);
        shouts.forEach(IShout::shout);
    }
}
