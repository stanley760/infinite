package io.adana.infinite.framework.etcd.api;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author stanley
 * @description etcd transaction builder for compare-and-swap operations Supports atomic multi-key
 *     operations with conditional logic
 * @date 2024-02-11
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EtcdTransaction {

    /** Conditions that must be satisfied for the transaction to succeed */
    @Builder.Default private List<TxnCondition> conditions = new ArrayList<>();

    /** Operations to execute if all conditions are met (success case) */
    @Builder.Default private List<TxnOperation> successOps = new ArrayList<>();

    /** Operations to execute if any condition fails (failure case) */
    @Builder.Default private List<TxnOperation> failureOps = new ArrayList<>();

    /** Add a condition to the transaction */
    public EtcdTransaction addCondition(TxnCondition condition) {
        this.conditions.add(condition);
        return this;
    }

    /** Add a success operation */
    public EtcdTransaction addSuccessOp(TxnOperation operation) {
        this.successOps.add(operation);
        return this;
    }

    /** Add a failure operation */
    public EtcdTransaction addFailureOp(TxnOperation operation) {
        this.failureOps.add(operation);
        return this;
    }

    /** Transaction condition (compare operation) */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TxnCondition {

        /** The key to check */
        private String key;

        /** Comparison target (value, version, modRevision, createRevision) */
        private CompareTarget target;

        /** Comparison result (EQUAL, NOT_EQUAL, LESS, GREATER) */
        private CompareResult result;

        /** The value to compare against */
        private String compareValue;

        /** The revision to compare against (for version/revision comparisons) */
        private Long compareRevision;

        public enum CompareTarget {
            VALUE,
            VERSION,
            MOD_REVISION,
            CREATE_REVISION
        }

        public enum CompareResult {
            EQUAL,
            NOT_EQUAL,
            LESS,
            GREATER
        }
    }

    /** Transaction operation (put or delete) */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TxnOperation {

        /** Operation type */
        private OpType opType;

        /** The key to operate on */
        private String key;

        /** The value (for PUT operations) */
        private String value;

        /** Lease ID (for PUT operations with lease) */
        private Long leaseId;

        public enum OpType {
            PUT,
            DELETE
        }
    }

    /**
     * Create a simple compare-and-swap transaction
     *
     * @param key the key to check
     * @param expectedValue the expected current value
     * @param newValue the new value to set
     * @return a transaction that atomically swaps values
     */
    public static EtcdTransaction createCompareAndSwap(
            String key, String expectedValue, String newValue) {
        return EtcdTransaction.builder()
                .conditions(
                        List.of(
                                TxnCondition.builder()
                                        .key(key)
                                        .target(TxnCondition.CompareTarget.VALUE)
                                        .result(TxnCondition.CompareResult.EQUAL)
                                        .compareValue(expectedValue)
                                        .build()))
                .successOps(
                        List.of(
                                TxnOperation.builder()
                                        .opType(TxnOperation.OpType.PUT)
                                        .key(key)
                                        .value(newValue)
                                        .build()))
                .build();
    }

    /**
     * Create a compare-and-delete transaction
     *
     * @param key the key to check and delete
     * @param expectedValue the expected current value
     * @return a transaction that deletes only if value matches
     */
    public static EtcdTransaction createCompareAndDelete(String key, String expectedValue) {
        return EtcdTransaction.builder()
                .conditions(
                        List.of(
                                TxnCondition.builder()
                                        .key(key)
                                        .target(TxnCondition.CompareTarget.VALUE)
                                        .result(TxnCondition.CompareResult.EQUAL)
                                        .compareValue(expectedValue)
                                        .build()))
                .successOps(
                        List.of(
                                TxnOperation.builder()
                                        .opType(TxnOperation.OpType.DELETE)
                                        .key(key)
                                        .build()))
                .build();
    }
}
