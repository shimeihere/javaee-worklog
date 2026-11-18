package com.example.report.dao;

/**
 * 事务回调：在同一个线程、同一个 Connection、同一个事务里执行多段 SQL。
 */
public interface TransactionCallback<T> {

    T doInTransaction() throws Exception;
}
