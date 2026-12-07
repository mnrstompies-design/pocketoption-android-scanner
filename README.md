# Pocket Option OTC Scanner — Android starter

This is a **starter Android Studio project**, not a finished scanner or installable APK.

## What Stage 1 does
- Installs as a basic Android app.
- Requests Android's official screen-capture consent.
- Starts a foreground service while capture permission is active.
- Does not log in to Pocket Option, access account credentials, place trades, or generate signals.

## Important limitations
The chart-reading engine is not implemented yet. The next stage must capture frames, let the user select the chart/indicator regions, and validate pixel/OCR detection against real Pocket Option screenshots. MACD/RSI values and candle colors must be verified before enabling any BUY/SELL alerts. Screen capture may be stopped by Android or the user at any time.

## Confirmed strategy configuration to implement later
- OTC pairs only; M1 chart.
- MACD: 12, 25, 55.
- RSI: 14; BUY threshold 30; SELL threshold 80.
- BUY requires MACD lower threshold 0.00014, RSI <= 30 within 2 candles, and latest histogram bar green.
- SELL requires MACD upper threshold 0.00017, RSI >= 80 within 2 candles, and latest histogram bar red.
- Evaluate 20 seconds before candle close.
- Incomplete conditions => WAIT.
- Manual trading only.

Note: The threshold-touch interpretation and histogram color mapping still require validation against the user's Pocket Option chart. Do not treat signals as proven or profitable.

## Build
Open this folder in Android Studio, allow Gradle sync, then Build > Build Bundle(s) / APK(s) > Build APK(s).
