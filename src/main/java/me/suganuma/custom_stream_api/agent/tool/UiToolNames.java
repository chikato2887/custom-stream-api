package me.suganuma.custom_stream_api.agent.tool;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.support.ToolUtils;

/**
 * {@link UiTool} が付いた {@code @Tool} メソッドの「ツール名」集合を求める。
 * <p>
 * ツール名の導出は Spring AI の {@link ToolUtils#getToolName(Method)} に委ねる。これにより
 * 実際に LLM へ登録され、ツール結果の {@code name} として返ってくる名前と必ず一致する
 * （{@code @Tool(name = "...")} の上書きにも追従する）。
 */
public final class UiToolNames {

	private UiToolNames() {
	}

	public static Set<String> from(Class<?>... toolClasses) {
		Set<String> names = new HashSet<>();
		for (Class<?> toolClass : toolClasses) {
			for (Method method : toolClass.getDeclaredMethods()) {
				if (method.isAnnotationPresent(UiTool.class) && method.isAnnotationPresent(Tool.class)) {
					names.add(ToolUtils.getToolName(method));
				}
			}
		}
		return Set.copyOf(names);
	}
}
