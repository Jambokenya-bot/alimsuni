# Prison framework

This directory vendors the `core`, `beer`, `reflection`, and `compiler` modules
from [miaojiaojiao/Prison](https://github.com/miaojiaojiao/Prison), revision
`7cac8fcd5ca9ce3a7d42ac4532dbeec18f3bc618`.

The framework is licensed under Apache License 2.0; see [LICENSE](LICENSE).
These modules are included only in the GitHub and F-Droid app variants. The
upstream sample application and its signing key are not included.

The upstream project builds against API 35 and requires Android 13 or newer.
Android 16 runtime compatibility has not been verified on a device.

Alimsuni removes the framework's automatic VPN startup. Virtual networking is
started only after the user enables it and approves Android's VPN consent
dialog.
