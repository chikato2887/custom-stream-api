package me.suganuma.custom_stream_api.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import tools.jackson.databind.ObjectMapper;

import me.suganuma.custom_stream_api.agent.tool.WeatherCardTool;

/**
 * ChatClient と advisor の配線。
 * <p>
 * ツールループは {@link ToolCallAdvisor} が担う（{@code streamToolCallResponses(true)} でツール call
 * チャンクを下流に通し、status 派生に使う）。ツール実行は {@link UiCaptureToolCallingManager} でラップし、
 * 結果 UI を sink に流す。
 */
@Configuration
public class ChatClientConfig {

	@Bean
	ChatClient chatClient(ChatModel chatModel, ToolCallingManager toolCallingManager,
			ObjectMapper objectMapper, WeatherCardTool weatherCardTool) {

		var uiCaptureManager = new UiCaptureToolCallingManager(toolCallingManager, objectMapper);

		var toolCallAdvisor = ToolCallAdvisor.builder()
				.toolCallingManager(uiCaptureManager)
				.advisorOrder(Ordered.HIGHEST_PRECEDENCE + 300)
				.streamToolCallResponses(true)
				.build();

		return ChatClient.builder(chatModel)
				.defaultTools(weatherCardTool)
				.defaultAdvisors(toolCallAdvisor)
				.build();
	}
}
