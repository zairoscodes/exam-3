package edu.charlotte.assignment09.models;

import java.io.Serializable;

public class Task implements Serializable {
	private String id;
	private String name;
	private String category;
	private String priorityName;
	private int priorityLevel;
	private String userId;

	public Task() {
	}

	public Task(String name, String category, String priorityName, int priorityLevel, String userId) {
		this.name = name;
		this.category = category;
		this.priorityName = priorityName;
		this.priorityLevel = priorityLevel;
		this.userId = userId;
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getPriorityName() {
		return priorityName;
	}

	public void setPriorityName(String priorityName) {
		this.priorityName = priorityName;
	}

	public int getPriorityLevel() {
		return priorityLevel;
	}

	public void setPriorityLevel(int priorityLevel) {
		this.priorityLevel = priorityLevel;
	}

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}
}
