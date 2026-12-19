# Stair Assistant / 智慧樓梯助手

A camera-free AIoT course experiment with a Xiaomi Pad 5 carried in a shoulder bag. Can a tablet distinguish stair ascent from descent? The project separates counts, offline classification and a bilingual audio replay.

## Step counting pilot, 12 December 2026

| Walk | Reference steps | Detector |
|---|---:|---:|
| A up | 11 | 12 |
| A down | 11 | 11 |
| B up | 13 | 14 |
| B down | 13 | 15 |

The four absolute errors average 1.00 step. RMSE is 1.225 steps. Mean absolute percentage error is 100 × (1/11 + 0/11 + 1/13 + 2/13) / 4 = 8.39%.

## Direction experiment, 15 December 2026

Three repeats in each direction on each staircase yielded 12 records. For each complete walk, compute the standard deviation and 95th percentile of acceleration magnitude (m/s²) and angular speed (rad/s). The accelerometer ran at about 52 Hz. Each fold fits the scaler and logistic regression on six walks from one staircase and evaluates the other six.

| Training staircase | Test staircase | Correct ascents | Correct descents |
|---|---|---:|---:|
| A | B | 3/3 | 3/3 |
| B | A | 3/3 | 3/3 |

These are exploratory results from two staircases in one session. Whole-walk features require the walk to finish. A live system needs tests with new walkers, device positions, pauses and level walking, including false cues per hour and cue latency. No clinical or fall-prevention claims follow from this experiment.

### Reproduce offline

Run these commands in this folder with Python 3.12 in a virtual environment.

```sh
python -m pip install numpy==2.3.5 scikit-learn==1.8.0
python analyze.py
```

The public CSV contains four derived features per walk. The up column uses 1 for ascent and 0 for descent. Rows follow A up, B up, A down and B down, with trials 01–03 in each group. The staircase and label never enter the feature matrix. Raw sensor logs and device metadata remain private. For local replication with the original exports, run `python analyze.py /path/to/exports` with the twelve A_Ascent_01.zip through B_Descent_03.zip archives containing Accelerometer.csv and Gyroscope.csv.

## Offline replay

Open [www/index.html](www/index.html) locally after downloading. Select a trial and choose English or Traditional Chinese. The replay uses stored counts, cadence and direction labels. Device speech depends on voice availability. The offline classifier runs separately. The Arduino optical and muscle sensor tests were bench experiments only.

- **Android** — With JDK 21, Android SDK Platform 35, Build Tools 35.0.0, OpenSSL and zip installed, set ANDROID_HOME and run `bash build.sh`. This creates a test APK with an ephemeral key. Rebuilding generates a different signature. Uninstall the prior test version before installing a new build.
- **iOS** — In a fresh checkout on a Mac with Node 22, Xcode and CocoaPods, run `bash mobile.sh ios`. Choose an Apple signing team and unique bundle ID in Xcode. Build and test on a simulator or iPhone.
- **Alternative Android build** — The Capacitor wrapper in `bash mobile.sh android` requires Gradle downloads. The direct SDK build above produced the test APK.

The Android signature and 24 language/trial combinations were checked. Physical installation, platform speech and the iOS build remain unverified. Use the replay seated for demonstration only.
