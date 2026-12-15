package com.shopping;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// 데이터베이스에 접속되는지 검사합니다.
@SpringBootTest
class DatabaseConnectionTest {

    @Autowired
    private DataSource dataSource;

    @Test
    void connect() throws Exception {
        // try 괄호 안에서 만든 객체는 자동으로 닫힙니다.
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(
                     "SELECT USER, TO_CHAR(SYSDATE, 'YYYY-MM-DD HH24:MI:SS') FROM DUAL")) {

            DatabaseMetaData meta = conn.getMetaData();
            System.out.println("접속 주소 : " + meta.getURL());
            System.out.println("제품 버전 : " + meta.getDatabaseProductVersion());

            assertThat(rs.next()).isTrue();
            System.out.println("접속 계정 : " + rs.getString(1));
            System.out.println("현재 시각 : " + rs.getString(2));
        }
    }
}
