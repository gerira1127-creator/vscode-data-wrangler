# ヘルプセンター サポートチャットボット

`docs/` に置いたヘルプセンターの記事（Markdown / テキスト）だけを根拠に回答する、ターミナルで動くサポートチャットボットです。
Anthropic Java SDK で Claude（`claude-opus-5-5`）を呼び出します。

## 仕組み

- **記事をまるごとコンテキストに渡す**: `docs/` 以下の記事をすべて document ブロックとして最初のメッセージに添付します。
  ベクトル DB や検索インデックスは不要です（記事の合計が数十万トークン程度までを想定）。
- **引用（citations）**: 回答の根拠になった記事のタイトルを「参照した記事」として表示します。
- **プロンプトキャッシュ**: 記事部分をキャッシュ（TTL 1 時間）するので、2 問目以降は入力コストと待ち時間が下がります。
- **ストリーミング**: 回答を生成しながら逐次表示します。
- **拒否時のフォールバック**: 安全分類器が誤って質問を拒否した場合、サーバー側で推奨モデルに自動で再試行します
  （`fallbacks: "default"`、beta `server-side-fallback-2026-07-01`）。

## 必要なもの

- Java 21 以上、Maven 3.9 以上
- Claude API の認証情報

```bash
ant auth login                       # ブラウザでサインイン（推奨）
# または
export ANTHROPIC_API_KEY=sk-ant-...  # Claude Console で発行した API キー
```

> Claude Code から実行する場合: Claude Code 自身の `/login` の期限切れ警告が出ていたら、先に `/login` を済ませてください。
> そのままだと Claude Code がこのサインインに切り替わり、会話が Console の組織で課金されることがあります。

## 実行

```bash
mvn -q compile exec:java                                   # ./docs を読み込む
mvn -q compile exec:java -Dexec.args="/path/to/your/docs"  # 別のフォルダを指定
```

```
あなた> パスワードの再設定リンクはいつまで有効ですか？

サポート> 再設定リンクの有効期限は 24 時間です。期限が切れた場合は……

参照した記事:
  - パスワードを再設定する
```

## 自社の記事に差し替える

`docs/` 内のサンプル記事を削除し、自社のヘルプ記事を `.md` または `.txt` で置いてください（サブフォルダ可）。
ファイル先頭の `# 見出し` が記事タイトル（引用元の表示名）になります。

記事の合計が大きくなり 1M トークンのコンテキストに収まらない場合は、質問ごとに関連記事だけを選んで添付する検索ステップが必要です。

## カスタマイズ

| 変更したいこと | 場所 |
|---|---|
| 口調・回答ルール | `HelpCenterChatbot.java` の `SYSTEM_PROMPT` |
| モデル | `MODEL` 定数 |
| 回答の深さとコスト | `outputConfig` の `effort`（`LOW` にすると速く・安く） |

## ファイル構成

```
help-center-chatbot/
├── pom.xml
├── docs/                         サンプルのヘルプ記事
└── src/main/java/com/example/helpbot/
    ├── HelpArticle.java          記事の読み込み
    └── HelpCenterChatbot.java    チャットループと Claude API 呼び出し
```
