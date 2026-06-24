package io.adana.infinite.framework.msg.rocketmq.example;

import java.util.Arrays;

/**
 * @author stanley
 * @description:
 * @date 2026-06-01 9:10
 * @version 1.0
 */
public class AlogriTest {

    public void merge(int[] nums1, int m, int[] nums2, int n) {
        int p1 = m - 1;
        int p2 = n - 1;
        int p = m + n - 1;
        while (p2 >= 0) {
            if (p1 >= 0 && nums1[p1] > nums2[p2]) {
                nums1[p] = nums1[p1];
                p1--;
            } else {
                nums1[p] = nums2[p2];
                p2--;
            }
            p--;
        }
    }

    public int removeElement(int[] nums, int val) {
        int size = 0;
        for (int num : nums) {
            if (num != val) {
                nums[size++] = num;
            }
        }
        return size;
    }

    public int removeDuplicates(int[] nums) {
        int k = 1;
        for (int i = 1; i < nums.length; i++) {
            if (nums[i] != nums[i - 1]) {
                nums[k++] = nums[i];
            }
        }
        return k;
    }

    public int removeDuplicatesTwice(int[] nums) {
        int start = 2;
        for (int i = 2; i < nums.length; i++) {
            if (nums[i] != nums[start - 2]) {
                nums[start++] = nums[i];
            }
        }
        // confirm the bound of the array
        return Math.min(start, nums.length);
    }

    /**
     * 示例 1：
     *
     * <p>输入：nums = [3,2,3] 输出：3 示例 2：
     *
     * <p>输入：nums = [2,2,1,1,1,2,2] 输出：2
     *
     * @param nums the input data
     * @return the majority element
     */
    public int majorityElement(int[] nums) {
        int ans = 0;
        int val = 0;
        for (int num : nums) {
            if (val == 0) {
                val = 1;
                ans = num;
            } else {
                val += (num == ans ? 1 : -1);
            }
        }
        return ans;
    }

    public void rotate(int[] nums, int k) {
        k = k % nums.length;
        reverse(nums, 0, nums.length - 1);
        // System.out.println("nums:" + Arrays.toString(nums));
        reverse(nums, 0, k - 1);
        // System.out.println("nums:" + Arrays.toString(nums));
        reverse(nums, k, nums.length - 1);
        System.out.println("nums:" + Arrays.toString(nums));
    }

    private void reverse(int[] nums, int start, int end) {
        while (start < end) {
            int temp = nums[start];
            nums[start++] = nums[end];
            nums[end--] = temp;
        }
    }

    /** 只能交易一次的最大利润 时间复杂度: O(n), 空间复杂度: O(1) */
    public int maxProfit(int[] prices) {
        if (prices == null || prices.length < 2) {
            return 0;
        }
        int minPrice = prices[0];
        int maxProfit = 0;
        for (int i = 1; i < prices.length; i++) {
            // 更新最低买入价格
            minPrice = Math.min(minPrice, prices[i]);
            // 计算当天卖出的利润，并更新最大利润
            maxProfit = Math.max(maxProfit, prices[i] - minPrice);
        }
        return maxProfit;
    }

    /** 可以交易多次的最大利润（贪心算法） 只要明天价格比今天高就交易 时间复杂度: O(n), 空间复杂度: O(1) */
    public int maxProfitMultiple(int[] prices) {
        if (prices == null || prices.length < 2) {
            return 0;
        }
        int maxProfit = 0;
        for (int i = 1; i < prices.length; i++) {
            // 只要有利润就累加
            if (prices[i] > prices[i - 1]) {
                maxProfit += prices[i] - prices[i - 1];
            }
        }
        return maxProfit;
    }

    public boolean canJump(int[] nums) {
        int step = 0;
        for (int i = 0; i < nums.length; i++) {
            if (i > step) {
                return false;
            }
            step = Math.max(step, i + nums[i]);
        }
        return true;
    }

    // {2,3,1,1,4};
    public int jump(int[] nums) {
        int ans = 0;
        int jump = 0;
        int nextJump = 0;
        for (int i = 0; i < nums.length - 1; i++) {
            nextJump = Math.max(nextJump, i + nums[i]);
            System.out.println("i:" + i + ", nextJump:" + nextJump);
            if (i == jump) {
                jump = nextJump;
                ans++;
            }
        }
        return ans;
    }

    public static void main(String[] args) {
        int[] nums1 = {0};
        int[] nums2 = {1};
        new AlogriTest().merge(nums1, 0, nums2, 1);
        System.out.print("nums:" + Arrays.toString(nums1));
        System.out.println();
        int[] nums = {3, 2, 2, 3};
        int i = new AlogriTest().removeElement(nums, 3);
        System.out.println(i);

        int[] nums3 = {1, 1, 2};
        int j = new AlogriTest().removeDuplicates(nums3);
        System.out.println(j);
        int[] nums4 = {1, 1, 1, 2, 2, 3};
        int k = new AlogriTest().removeDuplicatesTwice(nums4);
        System.out.println("k:" + k + ", nums4:" + Arrays.toString(nums4));
        int[] nums5 = {1};
        int l = new AlogriTest().removeDuplicatesTwice(nums5);
        System.out.println("l:" + l + ", nums5:" + Arrays.toString(nums5));

        //        int[] nums6 = {3,2,3};
        //        int m = new AlogriTest().majorityElement(nums6);
        //        System.out.println("m:" + m);
        int[] nums7 = {2, 2, 1, 1, 1, 2, 2};
        int n = new AlogriTest().majorityElement(nums7);
        System.out.println("majority element:" + n);

        int[] nums8 = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10};
        new AlogriTest().rotate(nums8, 13);

        int[] nums9 = {7, 1, 5, 3, 6, 4};
        int profit = new AlogriTest().maxProfit(nums9);
        System.out.println("max profit:" + profit);
        int mulprofit = new AlogriTest().maxProfitMultiple(nums9);
        System.out.println("max profit multiple:" + mulprofit);

        int[] nums10 = {2, 3, 1, 1, 4};
        boolean canJump = new AlogriTest().canJump(nums10);
        System.out.println("can jump:" + canJump);
        int jump = new AlogriTest().jump(nums10);
        System.out.println("jump:" + jump);
    }
}
