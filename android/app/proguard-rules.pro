# Circuit screens are Parcelable and resolved reflectively by key; keep their names.
-keepnames class * implements com.slack.circuit.runtime.screen.Screen
# A store failure's report names its error by class (SHL-039).
-keepnames class * extends java.lang.Throwable
