package me.suganuma.custom_stream_api.agent.tool;

import java.util.List;
import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import me.suganuma.custom_stream_api.protocol.CompanyUiComponent;

/**
 * ユーザーに選択肢ボタン（quick replies）を提示する UI を返すツール。
 * {@code returnDirect} は付けない（選択肢の提示内容を LLM にも渡して会話を継続するため）。
 */
@Component
public class ChoicesTool {

	@Tool(description = "ユーザーに選択肢ボタンを提示して回答を促す UI を表示する。"
			+ "選択肢を提示する場面では、テキストで列挙せず必ずこのツールを使うこと。")
	@UiTool
	public CompanyUiComponent showChoices(
			@ToolParam(description = "選択を促す見出し・質問文") String prompt,
			@ToolParam(description = "提示する選択肢ラベルの一覧") List<String> labels) {

		List<Map<String, Object>> options = labels.stream()
				.map(label -> Map.<String, Object>of("label", label, "value", label))
				.toList();

		return new CompanyUiComponent("choices", Map.of(
				"prompt", prompt,
				"options", options));
	}
}
