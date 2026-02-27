package com.example;

public class KMPAlgorithm {

    // 获取 Next 数组
    // next[i] 表示 pattern[0...i] 的最长相等前后缀长度
    public static int[] getNext(String pattern) {
        int[] next = new int[pattern.length()];
        int j = 0; // j 代表前缀末尾位置，也代表当前最长相等前后缀的长度
        next[0] = 0; // 第一个字符没有前后缀，长度为 0

        // i 代表后缀末尾位置，从 1 开始
        for (int i = 1; i < pattern.length(); i++) {
            // 1. 前后缀不匹配时，j 回退
            // 这里的 while 是 KMP 的精髓，类似动态规划，利用之前的 next 值回退
            while (j > 0 && pattern.charAt(i) != pattern.charAt(j)) {
                j = next[j - 1];
            }

            // 2. 前后缀匹配时，j 向后移
            if (pattern.charAt(i) == pattern.charAt(j)) {
                j++;
            }

            // 3. 更新 next[i]
            next[i] = j;
        }
        return next;
    }

    // KMP 搜索算法
    public static int kmpSearch(String text, String pattern) {
        if (pattern.length() == 0) return 0;

        int[] next = getNext(pattern);
        int j = 0; // 模式串的指针

        for (int i = 0; i < text.length(); i++) { // 主串指针 i 永不回退
            // 不匹配时，j 依据 next 数组回退
            while (j > 0 && text.charAt(i) != pattern.charAt(j)) {
                j = next[j - 1];
            }

            // 匹配时，j 和 i 同时后移
            if (text.charAt(i) == pattern.charAt(j)) {
                j++;
            }

            // 如果 j 到达模式串末尾，说明完全匹配
            if (j == pattern.length()) {
                return i - pattern.length() + 1; // 返回匹配的起始索引
            }
        }
        return -1; // 未找到
    }

    public static void main(String[] args) {
        String text = "aabaabaabf";
        String pattern = "aabaaf";
        int pos = kmpSearch(text, pattern);
        System.out.println("匹配起始位置: " + pos);
    }
}