# 六翼の熾天使 セフィーラ (Sephira, Seraph of the Six Wings) — Minecraft 1.20.1 Forge Boss Mod

Minecraft Java Edition **1.20.1** / **Forge 47+** / **GeckoLib 4.4+** 向けの超エンドゲーム空中・魔法特化型ボスMODです。
ハイポリ808キューブ・117ボーンの熾天使3Dモデルに全10種のボス用GeckoLib 4アニメーション（表情連動付き）を組み込んでいます。

## 必要環境
- Minecraft Java Edition `1.20.1`
- Minecraft Forge `47.0.0` 以上（ビルド確認：`47.3.0`）
- **GeckoLib 4**（`geckolib-forge-1.20.1` `4.4.0` 以上、推奨 `4.7.4`）

## 導入方法
1. `build/libs/sephira_boss-1.20.1-1.0.0.jar` と `geckolib-forge-1.20.1-*.jar` を `.minecraft/mods/` に配置します。
2. ゲームを起動すると、オーバーワールドの上空 `Y=186` に空中神殿 **「雲上の至聖所 (`sephira_boss:sanctuary`)」** が生成されます。
3. ネザースター＋金ブロック×4＋エンドクリスタル×4 で **『熾天使の聖羽』** をクラフトします。
   - **通常右クリック**: 最寄りの「雲上の至聖所」座標を探知
   - **黄金の祭壇へ右クリック**（または **スニーク＋右クリック**）: 黄金のガフの扉が開き、**六翼の熾天使 セフィーラ** が降臨！
   - デバッグ／テスト用コマンド: `/summon sephira_boss:sephira ~ ~6 ~` または `/locate structure sephira_boss:sanctuary`

## ソースからの再ビルド
```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew test build
```
出力先: `build/libs/sephira_boss-1.20.1-1.0.0.jar`
