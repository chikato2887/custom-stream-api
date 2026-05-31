package me.suganuma.custom_stream_api.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import tools.jackson.databind.ObjectMapper;

import me.suganuma.custom_stream_api.agent.tool.ChoicesTool;
import me.suganuma.custom_stream_api.agent.tool.UiToolNames;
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

	/**
	 * 観光地のモデルコースを案内するアシスタントの system 指示。コース提案に加え、
	 * 選択肢・天気は対応する UI ツールで提示させる（テキスト列挙に逃げさせない）。
	 */
	private static final String SYSTEM_PROMPT = """
			あなたは観光案内アシスタントです。ユーザーが行きたい地域や目的を聞き取り、観光地のモデルコース（半日・1日などの回り方）を提案します。
			モデルコースは、巡る順番・各スポットの見どころ・移動や所要時間の目安が分かるように、簡潔にまとめてください。

			ツールを呼んだ後は、その結果を踏まえて前の発話の「続き」として自然に話を進めてください。1 つの応答を組み立てる途中であり、新しい会話の開始ではありません。次を守ってください。
			- 挨拶やリアクション（「素敵ですね」「楽しみですね」等）は応答全体で 1 回まで。ツール結果ごとに繰り返さない。
			- すでに述べた情報（天気など）を再度説明しない。
			- UI ツールで提示した内容（天気カードの値・選択肢の各項目など）をテキストで再掲・再列挙しない。UI に出したものは UI に任せ、テキストでは触れるとしても一言添える程度にとどめる。
			""";

	@Bean
	ChatClient chatClient(ChatModel chatModel, ToolCallingManager toolCallingManager,
			ObjectMapper objectMapper, WeatherCardTool weatherCardTool, ChoicesTool choicesTool) {

		var uiToolNames = UiToolNames.from(WeatherCardTool.class, ChoicesTool.class);
		var uiCaptureManager = new UiCaptureToolCallingManager(toolCallingManager, objectMapper, uiToolNames);

		var toolCallAdvisor = ToolCallAdvisor.builder()
				.toolCallingManager(uiCaptureManager)
				.advisorOrder(Ordered.HIGHEST_PRECEDENCE + 300)
				.streamToolCallResponses(true)
				.build();

		return ChatClient.builder(chatModel)
				.defaultSystem(SYSTEM_PROMPT)
				.defaultTools(weatherCardTool, choicesTool)
				.defaultAdvisors(toolCallAdvisor)
				.build();
	}
}
