package me.suganuma.custom_stream_api.web;

/**
 * 社内独自のメッセージ型。1 発話を role + テキストで表す。
 */
public record CompanyMessage(Role role, String content) {

	public enum Role {
		USER, ASSISTANT, SYSTEM
	}
}
