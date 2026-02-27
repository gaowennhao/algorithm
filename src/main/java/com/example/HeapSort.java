package com.example;

import java.util.Arrays;

public class HeapSort {

    public static void heapSort(int[] a) {
        if(a == null || a.length == 0) {
            return;
        }
        int n = a.length;

        // 1. 建堆，从最后一个非叶子节点开始下沉
        for (int i = n / 2 - 1; i >= 0; i--) {
            siftDown(a, i, n);
        }

        // 2. 排序：把堆顶最大值依次换到末尾，并缩小堆范围
        for (int end = n - 1; end > 0; end--) {
            swap(a, 0, end);      // 最大值放到最终位置
            siftDown(a, 0, end);  // end 作为 heapSize（[0, end) 仍是堆）
        }
    }

    private static void siftDown(int[] a, int index, int heapSize) {
        while(true) {
            int left = index * 2 + 1;
            if(left >= heapSize) break; // 没有孩子，结束

            int right = left + 1;
            int largest = left;
            if(right < heapSize && a[right] > a[left]) {
                largest = right;
            }

            if(a[index] >= a[largest]) break; // 以满足大顶堆性质

            swap(a, index, largest);
            index = largest; // 继续向下
        }
    }

    private static void swap(int[] a, int i , int j) {
        if(i == j) return;
        int t = a[i];
        a[i] = a[j];
        a[j] = t;
    }

    public static void main(String[] args) {
        int[] a = {4, 10, 3, 5, 1, 2, 8, 6, 7, 9};
        heapSort(a);
        System.out.println(Arrays.toString(a)); // [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]
    }
}
