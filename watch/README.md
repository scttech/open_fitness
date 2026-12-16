# Open Fitness watch app

A Connect IQ app for the Forerunner 245 Music. So far it only tests whether a workout can travel
from the phone to the watch's saved workouts over Bluetooth.

## Setup
1. Install the [Connect IQ SDK](https://developer.garmin.com/connect-iq/sdk/) with the SDK Manager
   and download the Forerunner 245 Music device.
2. Create a developer key once, and keep it out of the repository:

       mkdir -p ~/.config/openfitness
       openssl genrsa 4096 | openssl pkcs8 -topk8 -inform PEM -outform DER -nocrypt -out ~/.config/openfitness/developer_key.der

## Build
    SDK="$(cat "$HOME/Library/Application Support/Garmin/ConnectIQ/current-sdk.cfg")"
    "$SDK/bin/monkeyc" -f monkey.jungle -d fr245m -y ~/.config/openfitness/developer_key.der -o build/OpenFitness.prg -w

Copy `build/OpenFitness.prg` to `GARMIN/APPS` on the watch over USB.

## Test
Install the debug build of the phone app and open its test screen:

    adb shell am start -n com.scttech.android.kotlin.openfitness/.debug.WatchTestActivity

Then open Open Fitness on the watch and press START. The phone must stay paired through Garmin Connect.
