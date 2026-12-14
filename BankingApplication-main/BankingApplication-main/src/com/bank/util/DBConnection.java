package com.bank.util;

import java.sql.Connection;
import java.sql.DriverManager;

public class DBConnection {

	private static final String URL = System.getenv().getOrDefault(
			"DB_URL", "jdbc:mysql://localhost:3306/banking_db");
	private static final String USER = System.getenv().getOrDefault("DB_USERNAME", "root");
	private static final String PASSWORD = System.getenv("DB_PASSWORD");

	public static Connection getConnection() {

		try {
			if (PASSWORD == null) {
				throw new IllegalStateException("DB_PASSWORD must be configured before opening a database connection.");
			}

			Class.forName("com.mysql.cj.jdbc.Driver");

			return DriverManager.getConnection(URL, USER, PASSWORD);

		} catch (Exception e) {
			e.printStackTrace();
		}

		return null;
	}
}

