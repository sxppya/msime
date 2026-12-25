# Agent Note: 26 键组字中放开上滑字符

Status: implemented

## Problem

26 键组字中（候选栏可见）时，字母键的滑动和长按一律按点按处理（`SwipeHintPolicy.tapsOnly`），防选词时误出符号。代价是打邮箱这类场景没法顺手上滑出 `@`：拼音 `shhgg` 还在组字，上滑 S 只会再进一个 `s`，必须先上屏或切英文。

## Decision

- **只放开符号方向滑动**：26 键 `bindLetterGestures` 的移动判定经 `GridKeyGesturePolicy.Gesture.move(..., composingSymbol=true)` 放行沿符号方向的纵滑（百度布局固定上滑，即上滑字符）；长按选项和反方向滑动组字中仍按点按，Z–M 下滑快捷维持原有组字中触发行为不变。14/18 键不改，仍只有引擎接受的斜杠放行。
- **原始拼音上屏再接字符**：松手走既有 `commitLetterHint` → `commitNineKeyLiteral`，先 `CommitRaw` 把组字拼音原样上屏再接字符，`shhgg` 上滑 S 出 `shhgg@`。中文标点转写的那几个提示（`!`、`(`、`)`、`?`）仍走 Engine 标点路由，按首选结束组字再接中文标点，与空闲时一致。

## Alternatives considered

- **首选候选上屏再接字符** — 打邮箱时拼音串本身就是要上屏的文本，首选上屏会把 `shhgg` 变成汉字再接 `@`，与使用场景不符；且字面路径本来就是原始上屏，不用新造提交方式。
- **长按和反方向选项一并放开** — 组字中打开选项更容易误触、拖选期间候选栏状态还会变；用户明确只要上滑字符。

## Consequences

- 组字中快速打字时纵向误滑超过「滑动距离」会出符号并结束组字，手感与空闲时一致；觉得误触多可调大「滑动距离」或关「滑动输入符号」，关掉后组字中同样不触发。
- 滑出后滑回取消（`DISARMED`）组字中同样可用，松手什么都不输入、组字保留。

## Verification

- 策略层既有 JVM 冒烟 `GridKeyGesturePolicySmoke` 已覆盖组字中放行符号方向、反方向仍点按、关闭滑动后仍点按；本次只改 26 键调用方传参。
- 未真机验证：组字中上滑 S 出 `shhgg@`、长按仍进字母、滑回取消保留组字。
