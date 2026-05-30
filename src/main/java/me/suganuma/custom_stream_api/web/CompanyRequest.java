package me.suganuma.custom_stream_api.web;

import java.util.List;

/**
 * 社内独自のチャットリクエスト型。
 *
 * @param conversationId 会話の識別子
 * @param messages       これまでのやり取り（末尾が今回のユーザー入力）
 * @param model          利用モデルの上書き（null ならプロバイダーのデフォルト）
 */
public record CompanyRequest(String conversationId, List<CompanyMessage> messages, String model) {
}
