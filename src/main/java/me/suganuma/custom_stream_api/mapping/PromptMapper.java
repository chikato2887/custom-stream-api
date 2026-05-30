package me.suganuma.custom_stream_api.mapping;

import java.util.List;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Component;

import me.suganuma.custom_stream_api.web.CompanyMessage;
import me.suganuma.custom_stream_api.web.CompanyRequest;

/**
 * 社内 Request → Spring AI のメッセージ列（in 変換）。Spring AI 型をここから内側に閉じ込める。
 */
@Component
public class PromptMapper {

	public List<Message> toMessages(CompanyRequest request) {
		return request.messages().stream().map(this::toMessage).toList();
	}

	private Message toMessage(CompanyMessage message) {
		return switch (message.role()) {
			case USER -> new UserMessage(message.content());
			case ASSISTANT -> new AssistantMessage(message.content());
			case SYSTEM -> new SystemMessage(message.content());
		};
	}
}
