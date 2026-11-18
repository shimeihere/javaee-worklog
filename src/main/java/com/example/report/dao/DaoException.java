package com.example.report.dao;

/**
 * Dao 层统一运行时异常。
 * <p>
 * 目的：把受检的 SQLException 收敛成运行时异常，让 Servlet 层不必到处 try-catch；
 * 需要在事务中回滚时，BaseDao 捕获 RuntimeException 统一 rollback 后再抛出。
 */
public class DaoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DaoException(String message) {
        super(message);
    }

    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }
}
