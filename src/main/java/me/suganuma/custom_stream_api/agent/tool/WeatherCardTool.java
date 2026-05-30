package me.suganuma.custom_stream_api.agent.tool;

import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import me.suganuma.custom_stream_api.protocol.CompanyUiComponent;

/**
 * 独自 UI 用 JSON を返すツール例。{@code returnDirect} は付けない（結果を LLM にも渡して会話を継続するため）。
 */
@Component
public class WeatherCardTool {

	@Tool(description = "指定地点の現在の天気をカード UI で表示する。"
			+ "天気を伝える場面では、テキストで説明せず必ずこのツールを使うこと。")
	@UiTool
	public CompanyUiComponent showWeatherCard(@ToolParam(description = "地点名（例: 東京）") String location) {
		return buildWeatherCardJson(location);
	}

	private CompanyUiComponent buildWeatherCardJson(String location) {
		// NOTE: 実天気 API 連携は未実装。UI 整形と配線を確認するためのスタブ値。
		return new CompanyUiComponent("weather_card", Map.of(
				"location", location,
				"tempC", 22,
				"condition", "晴れ",
				"humidity", 48));
	}
}
