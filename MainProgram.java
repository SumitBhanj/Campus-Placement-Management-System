package com.codegnan.app.javaapp.program;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Scanner;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import java.math.BigDecimal;

public class MainProgram {

	public static void main(String[] args) {
		String url = "jdbc:mysql://localhost:3306/campus_placement";
		String user = "root";
		String password = "Sumit"; // change this

		try (Scanner sc = new Scanner(System.in);
				Connection connection = DriverManager.getConnection(url, user, password)) {

			boolean running = true;

			while (running) {
				System.out.println("\nMAIN MENU");
				System.out.println("1. Register student");
				System.out.println("2. Admin menu");
				System.out.println("3. Student menu");
				System.out.println("0. Exit");
				System.out.print("Enter choice: ");

				String choice = sc.nextLine().trim();

				switch (choice) {
				case "1": {
					System.out.print("Name: ");
					String name = sc.nextLine().trim();
					System.out.print("Department: ");
					String department = sc.nextLine().trim();
					if (name.isEmpty() || department.isEmpty()) {
						System.out.println("Name and department cannot be blank.");
						break;
					}

					System.out.print("Six semester marks (comma separated): ");
					String[] parts = sc.nextLine().split(",", -1);
					if (parts.length != 6) {
						System.out.println("Enter exactly six marks.");
						break;
					}

					int[] marks = new int[6];
					int total = 0;
					boolean valid = true;
					for (int i = 0; i < 6; i++) {
						try {
							marks[i] = Integer.parseInt(parts[i].trim());
						} catch (NumberFormatException e) {
							valid = false;
							break;
						}
						if (marks[i] < 0 || marks[i] > 100) {
							valid = false;
							break;
						}
						total += marks[i];
					}
					if (!valid) {
						System.out.println("Each mark must be a whole number from 0 to 100.");
						break;
					}

					System.out.print("Skills (comma separated): ");
					Set<String> skills = new HashSet<>();
					for (String s : sc.nextLine().split(",")) {
						String skill = s.trim().toUpperCase(Locale.ROOT);
						if (!skill.isEmpty()) {
							skills.add(skill);
						}
					}

					connection.setAutoCommit(false);
					try {
						int studentId;
						try (PreparedStatement ps = connection.prepareStatement(
								"INSERT INTO students(student_name, department) VALUES (?, ?)",
								Statement.RETURN_GENERATED_KEYS)) {
							ps.setString(1, name);
							ps.setString(2, department);
							ps.executeUpdate();
							try (ResultSet keys = ps.getGeneratedKeys()) {
								if (!keys.next()) {
									throw new SQLException("Student ID was not generated");
								}
								studentId = keys.getInt(1);
							}
						}

						try (PreparedStatement ps = connection.prepareStatement(
								"INSERT INTO student_semester_marks(student_id, semester_no, percentage) VALUES (?, ?, ?)")) {
							for (int i = 0; i < 6; i++) {
								ps.setInt(1, studentId);
								ps.setInt(2, i + 1);
								ps.setInt(3, marks[i]);
								ps.addBatch();
							}
							ps.executeBatch();
						}

						try (PreparedStatement ps = connection.prepareStatement(
								"INSERT INTO student_skills(student_id, skill_name) VALUES (?, ?)")) {
							for (String skill : skills) {
								ps.setInt(1, studentId);
								ps.setString(2, skill);
								ps.addBatch();
							}
							ps.executeBatch();
						}

						connection.commit();
						System.out.println("Student saved. ID: " + studentId);
						System.out.printf("Average: %.2f%n", total / 6.0);
					} catch (SQLException e) {
						connection.rollback();
						System.out.println("Registration failed: " + e.getMessage());
					} finally {
						connection.setAutoCommit(true);
					}
					break;
				}
				
				
				
				case "2": {
					boolean adminRunning = true;
					while (adminRunning) {
						System.out.println("\nADMIN MENU");
						System.out.println("1. View all students");
						System.out.println("2. Add a job");
						System.out.println("3. View all jobs");
						System.out.println("4. View all applications");
						System.out.println("5. Update application status");
						System.out.println("6. View reports");
						System.out.println("0. Back to main menu");
						System.out.print("Enter choice: ");

						switch (sc.nextLine().trim()) {
						case "1": {
							boolean found = false;
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT student_id, student_name, department FROM students ORDER BY student_id");
									PreparedStatement marksPs = connection.prepareStatement(
											"SELECT percentage FROM student_semester_marks WHERE student_id = ? ORDER BY semester_no");
									PreparedStatement skillsPs = connection.prepareStatement(
											"SELECT skill_name FROM student_skills WHERE student_id = ? ORDER BY skill_name");
									ResultSet rs = ps.executeQuery()) {
								while (rs.next()) {
									found = true;
									int id = rs.getInt("student_id");
									System.out.println("\nID: " + id + " | " + rs.getString("student_name")
											+ " | " + rs.getString("department"));

									marksPs.setInt(1, id);
									System.out.print("Marks:");
									try (ResultSet m = marksPs.executeQuery()) {
										while (m.next()) {
											System.out.print(" " + m.getInt(1));
										}
									}

									skillsPs.setInt(1, id);
									System.out.print("\nSkills:");
									try (ResultSet s = skillsPs.executeQuery()) {
										while (s.next()) {
											System.out.print(" " + s.getString(1));
										}
									}
									System.out.println();
								}
							}
							if (!found) {
								System.out.println("No records found");
							}
							break;
						}
						case "2": {
							System.out.print("Company name: ");
							String company = sc.nextLine().trim();
							System.out.print("Job title: ");
							String title = sc.nextLine().trim();
							System.out.print("Minimum average percentage: ");
							String minText = sc.nextLine().trim();
							if (company.isEmpty() || title.isEmpty()) {
								System.out.println("Company and title cannot be blank.");
								break;
							}
							BigDecimal min;
							try {
								min = new BigDecimal(minText);
							} catch (NumberFormatException e) {
								System.out.println("Enter a valid number.");
								break;
							}
							if (min.compareTo(BigDecimal.ZERO) < 0 || min.compareTo(new BigDecimal("100")) > 0) {
								System.out.println("Percentage must be from 0 to 100.");
								break;
							}
							try (PreparedStatement ps = connection.prepareStatement(
									"INSERT INTO jobs(company_name, job_title, min_percentage) VALUES (?, ?, ?)",
									Statement.RETURN_GENERATED_KEYS)) {
								ps.setString(1, company);
								ps.setString(2, title);
								ps.setBigDecimal(3, min);
								ps.executeUpdate();
								try (ResultSet keys = ps.getGeneratedKeys()) {
									if (keys.next()) {
										System.out.println("Job added. ID: " + keys.getInt(1));
									}
								}
							}
							break;
						}
						case "3": {
							boolean found = false;
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT job_id, company_name, job_title, min_percentage FROM jobs ORDER BY job_id");
									ResultSet rs = ps.executeQuery()) {
								while (rs.next()) {
									found = true;
									System.out.println(rs.getInt(1) + " | " + rs.getString(2) + " | "
											+ rs.getString(3) + " | Min: " + rs.getBigDecimal(4));
								}
							}
							if (!found) {
								System.out.println("No records found");
							}
							break;
						}
						case "4": {
							boolean found = false;
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT a.application_id, a.student_id, s.student_name, a.job_id, "
											+ "j.company_name, j.job_title, a.application_status "
											+ "FROM job_applications a "
											+ "JOIN students s ON s.student_id = a.student_id "
											+ "JOIN jobs j ON j.job_id = a.job_id "
											+ "ORDER BY a.application_id");
									ResultSet rs = ps.executeQuery()) {
								while (rs.next()) {
									found = true;
									System.out.println("App " + rs.getInt(1) + " | Student " + rs.getInt(2) + " "
											+ rs.getString(3) + " | Job " + rs.getInt(4) + " " + rs.getString(5)
											+ " - " + rs.getString(6) + " | " + rs.getString(7));
								}
							}
							if (!found) {
								System.out.println("No records found");
							}
							break;
						}
						case "5": {
							System.out.print("Application ID: ");
							int applicationId;
							try {
								applicationId = Integer.parseInt(sc.nextLine().trim());
							} catch (NumberFormatException e) {
								System.out.println("Enter a valid ID.");
								break;
							}
							System.out.print("New status (SELECTED/REJECTED): ");
							String status = sc.nextLine().trim().toUpperCase(Locale.ROOT);
							if (!status.equals("SELECTED") && !status.equals("REJECTED")) {
								System.out.println("Status must be SELECTED or REJECTED.");
								break;
							}
							try (PreparedStatement ps = connection.prepareStatement(
									"UPDATE job_applications SET application_status = ? "
											+ "WHERE application_id = ? AND application_status = 'PENDING'")) {
								ps.setString(1, status);
								ps.setInt(2, applicationId);
								if (ps.executeUpdate() == 1) {
									System.out.println("Status updated.");
								} else {
									System.out.println("Application not found or already decided.");
								}
							}
							break;
						}
						case "6": {
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT (SELECT COUNT(*) FROM students), (SELECT COUNT(*) FROM jobs), "
											+ "(SELECT COUNT(*) FROM job_applications)");
									ResultSet rs = ps.executeQuery()) {
								if (rs.next()) {
									System.out.println("Total students: " + rs.getInt(1));
									System.out.println("Total jobs: " + rs.getInt(2));
									System.out.println("Total applications: " + rs.getInt(3));
								}
							}
							int pending = 0;
							int selected = 0;
							int rejected = 0;
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT application_status, COUNT(*) FROM job_applications GROUP BY application_status");
									ResultSet rs = ps.executeQuery()) {
								while (rs.next()) {
									switch (rs.getString(1)) {
									case "PENDING":
										pending = rs.getInt(2);
										break;
									case "SELECTED":
										selected = rs.getInt(2);
										break;
									case "REJECTED":
										rejected = rs.getInt(2);
										break;
									}
								}
							}
							System.out.println("PENDING: " + pending);
							System.out.println("SELECTED: " + selected);
							System.out.println("REJECTED: " + rejected);
							break;
						}
						case "0":
							adminRunning = false;
							break;
						default:
							System.out.println("Invalid choice. Try again.");
						}
					}
					break;
				}
				
				
				
				case "3": {
					System.out.print("Enter your student ID: ");
					int studentId;
					try {
						studentId = Integer.parseInt(sc.nextLine().trim());
					} catch (NumberFormatException e) {
						System.out.println("Enter a valid ID.");
						break;
					}
					try (PreparedStatement ps = connection.prepareStatement(
							"SELECT 1 FROM students WHERE student_id = ?")) {
						ps.setInt(1, studentId);
						try (ResultSet rs = ps.executeQuery()) {
							if (!rs.next()) {
								System.out.println("Student not found");
								break;
							}
						}
					}

					boolean studentRunning = true;
					while (studentRunning) {
						System.out.println("\nSTUDENT MENU");
						System.out.println("1. View my profile");
						System.out.println("2. View jobs");
						System.out.println("3. Apply for a job");
						System.out.println("4. View my applications");
						System.out.println("0. Back to main menu");
						System.out.print("Enter choice: ");

						switch (sc.nextLine().trim()) {
						case "1": {
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT student_name, department FROM students WHERE student_id = ?")) {
								ps.setInt(1, studentId);
								try (ResultSet rs = ps.executeQuery()) {
									if (rs.next()) {
										System.out.println(rs.getString(1) + " | " + rs.getString(2));
									}
								}
							}
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT semester_no, percentage FROM student_semester_marks WHERE student_id = ? ORDER BY semester_no")) {
								ps.setInt(1, studentId);
								try (ResultSet rs = ps.executeQuery()) {
									while (rs.next()) {
										System.out.println("Semester " + rs.getInt(1) + ": " + rs.getInt(2));
									}
								}
							}
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT skill_name FROM student_skills WHERE student_id = ? ORDER BY skill_name")) {
								ps.setInt(1, studentId);
								try (ResultSet rs = ps.executeQuery()) {
									System.out.print("Skills:");
									while (rs.next()) {
										System.out.print(" " + rs.getString(1));
									}
									System.out.println();
								}
							}
							break;
						}
						case "2": {
							boolean found = false;
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT job_id, company_name, job_title, min_percentage FROM jobs ORDER BY job_id");
									ResultSet rs = ps.executeQuery()) {
								while (rs.next()) {
									found = true;
									System.out.println(rs.getInt(1) + " | " + rs.getString(2) + " | "
											+ rs.getString(3) + " | Min: " + rs.getBigDecimal(4));
								}
							}
							if (!found) {
								System.out.println("No records found");
							}
							break;
						}
						case "3": {
							System.out.print("Job ID: ");
							int jobId;
							try {
								jobId = Integer.parseInt(sc.nextLine().trim());
							} catch (NumberFormatException e) {
								System.out.println("Enter a valid ID.");
								break;
							}
							BigDecimal min = null;
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT min_percentage FROM jobs WHERE job_id = ?")) {
								ps.setInt(1, jobId);
								try (ResultSet rs = ps.executeQuery()) {
									if (rs.next()) {
										min = rs.getBigDecimal(1);
									}
								}
							}
							if (min == null) {
								System.out.println("Job not found");
								break;
							}
							BigDecimal average = null;
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT AVG(percentage) FROM student_semester_marks WHERE student_id = ?")) {
								ps.setInt(1, studentId);
								try (ResultSet rs = ps.executeQuery()) {
									if (rs.next()) {
										average = rs.getBigDecimal(1);
									}
								}
							}
							if (average == null || average.compareTo(min) < 0) {
								System.out.println("Not eligible. Your average is below the job minimum.");
								break;
							}
							try (PreparedStatement ps = connection.prepareStatement(
									"INSERT INTO job_applications(student_id, job_id, application_status) VALUES (?, ?, 'PENDING')")) {
								ps.setInt(1, studentId);
								ps.setInt(2, jobId);
								ps.executeUpdate();
								System.out.println("Application submitted.");
							} catch (SQLException e) {
								if (e.getErrorCode() == 1062) {
									System.out.println("You have already applied for this job.");
								} else {
									System.out.println("Application failed: " + e.getMessage());
								}
							}
							break;
						}
						case "4": {
							boolean found = false;
							try (PreparedStatement ps = connection.prepareStatement(
									"SELECT a.application_id, j.job_title, j.company_name, a.application_status "
											+ "FROM job_applications a JOIN jobs j ON j.job_id = a.job_id "
											+ "WHERE a.student_id = ? ORDER BY a.application_id")) {
								ps.setInt(1, studentId);
								try (ResultSet rs = ps.executeQuery()) {
									while (rs.next()) {
										found = true;
										System.out.println(rs.getInt(1) + " | " + rs.getString(2) + " | "
												+ rs.getString(3) + " | " + rs.getString(4));
									}
								}
							}
							if (!found) {
								System.out.println("No records found");
							}
							break;
						}
						case "0":
							studentRunning = false;
							break;
						default:
							System.out.println("Invalid choice. Try again.");
						}
					}
					break;
				}
				case "0":
					running = false;
					System.out.println("Goodbye!");
					break;
				default:
					System.out.println("Invalid choice. Try again.");
				}
			}
		} catch (SQLException e) {
			System.out.println("Database error: " + e.getMessage());
		}
	}
}