package me.suganuma.custom_stream_api.agent.tool;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * {@code @Tool} メソッドのうち、戻り値を
 * {@link me.suganuma.custom_stream_api.protocol.CompanyUiComponent} としてクライアントへ
 * stream するものを示すマーカー。これが付いたツールの結果だけが UI sink に流れる。
 * <p>
 * 付いていないツール（例: LLM へ渡すだけの生データを返すツール）の結果は、従来どおり
 * 会話履歴経由で LLM にのみ渡り、クライアントには出ない。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface UiTool {
}
