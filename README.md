# Password Generator (Android)

ローカルで動くパスワード生成アプリです。ネットワーク通信は一切しません。
パッケージ名: `com.otsukimi.passgen` / minSdk 26 / targetSdk 34

## 機能

- パスワード長は自由入力（8〜64）とスライダーで調整
- 数字と記号の個数を +/- ステッパーで指定（合計が全長を超えないよう制限）
- 記号は `!@#$%^&*` のみ
- 紛らわしい文字（`Il1O0o|`）を除外するスイッチ
- テーマ切り替え: ライト / ダーク / OLED / 自動（カード下部のドロップダウン、設定は保存されます）
- 大きな独立コピーボタン
- 生成には `SecureRandom` + Fisher-Yates シャッフルを使用

## 実装について

- 素の Java のみで実装しています（Android標準コンポーネントのみ、Compose・外部ライブラリ不使用）
- ソースは `app/src/main/java/com/otsukimi/passgen/MainActivity.java` の単一ファイルが本体です
- このアプリは Gradle を使わず、手動ビルドパイプライン（aapt2 → javac → D8 → zipalign → apksigner）でビルドしています。そのため Gradle の設定ファイルはこのリポジトリには含んでいません
