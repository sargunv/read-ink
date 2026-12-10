# The Onyx SDK references fastjson2 from helpers ink never calls; ink excludes the dependency.
-dontwarn com.alibaba.fastjson2.**

# Keep the SDK's device backend names readable in ink's device-detection log.
-keepnames class com.onyx.android.sdk.device.** extends com.onyx.android.sdk.device.BaseDevice
