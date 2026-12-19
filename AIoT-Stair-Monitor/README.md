# Stair Pulse · 智慧樓梯助手

**19 December 2026 · Android research prototype**  
**2026 年 12 月 19 日 · Android 研究原型**

A Xiaomi Pad 5 records motion while an Arduino UNO streams ambient light and two optical channels. The app also runs a separate survey classifier offline.  
小米平板 5 記錄動作，Arduino UNO 傳送環境光及雙通道光學訊號。平板另外執行離線問卷分類模型。

**The classifier estimates self-reported past-year fall history. It cannot forecast a fall on the next stair.**  
**模型估計受訪者過去一年曾自述跌倒的機率，無法預測下一次上下樓梯是否會跌倒。**

[Android source](android/) · [Pulse estimator](android/Pulse.java) · [Model inference](android/Model.java) · [Chart code](figures.py) · [Earlier prototype](legacy.md)  
[Android 原始碼](android/) · [脈搏估算](android/Pulse.java) · [模型推論](android/Model.java) · [繪圖程式](figures.py) · [早期原型](legacy.md)

## 01 · Direction and counting / 方向分類與計步

![Stair trials 樓梯測試](figures/stairs.png)

Across 12 complete walks, each fold trained on one staircase and tested on the other. Acceleration alone and the combined model each classified 12/12 correctly. Angular velocity alone classified 9/12.  
共 12 次完整行程，兩座樓梯輪流用於訓練與測試。單用加速度與合併模型皆答對 12 次，單用角速度答對 9 次。

The four features are the standard deviation and 95th percentile of each sensor's vector magnitude. A separate four-walk pilot had a mean absolute error of one step.  
四項特徵為兩種感測器向量大小各自的標準差與第 95 百分位數。另四次計步試驗的平均絕對誤差為一步。

This small pilot tests complete walks. In the app, the user selects direction before starting. Speech onset requests the torch. The IMU estimate appears after a qualifying trial.  
本小型試驗使用完整行程。使用者先手動選擇方向，語音啟動時程式請求開燈，符合條件的行程結束後才顯示慣性感測方向估計。

## 02 · Sensor bench test / 桌面感測測試

![Bench response 桌面反應](figures/bench.png)

The 60.71 s recording contained 5,765 UNO readings and 6,316 tablet motion events. A trailing 21-sample median crossed the low-light threshold for 14.42 s.  
60.71 秒內共取得 5,765 筆 UNO 讀值及 6,316 筆平板動作事件。最近 21 筆讀值的中位數達低光門檻共 14.42 秒。

White paper raised infrared and red counts while the LDR returned near baseline. Reflection alone cannot confirm a pulse. The torch can affect measured light.  
白紙使紅外光與紅光讀值升高，光敏電阻則回到接近基準值。單靠反射無法確認脈搏，手電筒也可能影響光線讀值。

## 03 · Fingertip pulse / 指尖脈搏

![Pulse windows 脈搏視窗](figures/pulse.png)

During a seated 46.86 s recording, the app accepted 32 of 34 overlapping windows. Median estimated pulse was 97.5 BPM, range 91–102. The display logic cleared the estimate after contact ended.  
坐姿錄製 46.86 秒，共 34 個重疊視窗，其中 32 個通過檢查。脈搏估計中位數為每分鐘 97.5 次，範圍 91–102 次。接觸結束後程式清除估計值。

Java replay matched all 4,703 exported UNO rows for both BPM and signal state. Six duplicate rows and one skipped sample number occurred at startup. No independent pulse reference or oxygen saturation measurement was available.  
Java 回放的脈搏與訊號狀態逐筆符合全部 4,703 筆 UNO 紀錄。啟動時有六筆重複及一個缺號。未使用獨立脈搏參考儀器，亦未量測血氧飽和度。

The estimator compares red and infrared spectral peaks every 100 samples using 800 readings. A motion or contact failure suppresses the value.  
估算器每 100 筆更新一次，利用 800 筆樣本比較紅光和紅外光的頻譜峰值。動作過大或接觸不良時暫停顯示。

```java
// Pulse.java • Require channel agreement / 雙通道需一致
int f=peak(x,fs),g=peak(y,fs);
if(f==0||g==0||Math.abs(f-g)>4)return;
bpm=(f+g+1)/2;
```

## 04 · Survey model / 問卷模型

![Classification 分類表現](figures/model.png)

[CDC BRFSS 2020](https://www.cdc.gov/brfss/annual_data/annual_2020.html) provided 129,260 respondents aged 65+ with known responses. Of these, 37,364 reported falls. We excluded FALL12MN and FALLINJ4 from predictors.  
[CDC BRFSS 2020](https://www.cdc.gov/brfss/annual_data/annual_2020.html) 共有 129,260 名 65 歲以上受訪者提供有效回答，其中 37,364 人自述曾跌倒。預測變數排除跌倒次數與跌倒受傷次數。

The unweighted split used 90,482 training, 19,389 validation and 19,389 test records. Validation selected histogram gradient boosting and a Youden threshold of 0.25547.  
未加權資料分為訓練集 90,482 筆、驗證集及測試集各 19,389 筆。驗證集選出直方圖梯度提升模型，Youden 門檻為 0.25547。

Test sensitivity was 66.81% and specificity 59.36%. The model missed 1,860 reported cases and flagged 5,602 respondents without reported falls. The AUROC interval uses 1,000 participant bootstrap samples.  
測試敏感度為 66.81%，特異度為 59.36%。模型漏判 1,860 名曾自述跌倒者，並誤判 5,602 名未自述跌倒者。AUROC 信賴區間以受訪者為單位重抽樣 1,000 次。

![Calibration and permutation 校準與特徵置換](figures/calibration.png)

Walking difficulty produced the largest average AUROC drop across ten permutations. The app stores a separate questionnaire snapshot with manual diary entries. Period averages describe saved scores, not cumulative risk.  
十次置換中，行走困難造成最大的平均 AUROC 降幅。手動新增日誌時另存問卷分數，各期間平均值表示已存分數的平均，不能解讀為累積風險。

## 05 · Reproduce / 重現

From android/, use Python 3, JDK 21, Android SDK 35 with Build Tools 35.0.0, zip and OpenSSL. Set ANDROID_HOME. Each build creates a temporary signing key.  
進入 android/，準備 Python 3、JDK 21、Android SDK 35、Build Tools 35.0.0、zip 與 OpenSSL。設定 ANDROID_HOME。每次建置會建立臨時簽署金鑰。

```bash
bash verify.sh
bash replay.sh
bash build.sh
```

Run replay.sh with an optional local sensor CSV to check exported values. The model uses 121 trees and 18 encoded features. A fictional profile gave 40.32% in Python, Java and on the tablet.  
可將本機感測 CSV 傳給 replay.sh 核對匯出值。模型含 121 棵樹及 18 項編碼特徵。虛構範例在 Python、Java 與平板上皆顯示 40.32%。

Run python figures.py with NumPy, Matplotlib and a CJK font to redraw aggregate charts. Raw recordings and personal profiles are excluded. No combined stair-fall outcome study has been conducted.  
使用 NumPy、Matplotlib 與中文字型執行 python figures.py 可重繪彙整圖表。未公開原始紀錄及個人問卷，亦尚未進行整合感測與樓梯跌倒結果的研究。

## Beta disclaimer / Beta 測試版免責聲明

**StairPulseConnect is a beta research and educational prototype, not a validated medical device.**  
**StairPulseConnect 為 Beta 測試版研究與教學原型，並非經驗證的醫療器材。**

Pulse estimates, stair classification and lighting functions may be inaccurate or fail. Automatic flashlight activation and lux calibration have not been validated. Do not rely on the app for fall prevention, diagnosis, treatment or emergency decisions. The survey classifier estimates retrospective self-reported fall history, not future fall risk.  
脈搏估計、樓梯分類及照明功能可能不準確或失效。自動手電筒啟動及照度校準尚未驗證。請勿依賴本程式進行跌倒預防、診斷、治療或緊急決策。問卷模型估計過去自述跌倒史，而非未來跌倒風險。

Test only in a safe environment; do not operate the tablet while walking on stairs. Android compatibility and USB sensor connectivity may vary.  
請僅於安全環境測試，勿在上下樓梯時操作平板。Android 相容性與 USB 感測器連線可能因裝置而異。
