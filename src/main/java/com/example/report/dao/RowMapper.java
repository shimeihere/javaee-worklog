package com.example.report.dao;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 行映射器：把 ResultSet 当前行转成实体。
 * 用原生 lambda 即可，不需要任何框架。
 */
public interface RowMapper<T> {

    T map(ResultSet rs) throws SQLException;
}
