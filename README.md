# Cordova OTP Retriever Plugin

A Cordova plugin to automatically retrieve OTP from SMS messages using the Google SMS Retriever API on Android.

## Installation

```bash
cordova plugin add <path-to-plugin-directory>
```

## Usage

To start listening for an OTP, call the `start` method:

```javascript
cordova.plugins.otpRetriever.start(
    function (otp) {
        console.log("OTP received: " + otp);
        // Fill the OTP in your form
    },
    function (error) {
        console.error(error);
    }
);
```

## SMS Message Format

For the SMS Retriever API to work, your SMS message must be formatted as follows:

-   It must start with the prefix `<#>`.
-   It must end with an 11-character hash string that identifies your app.

Example:

```
<#> Your verification code is 12345.
FA+9qCX9VSu
```

**Note:** The OTP itself can be anywhere in the message. The plugin will extract the first numeric sequence of 4 to 8 digits that it finds.

## Generating the App Hash

The 11-character app hash is generated from your app's signing certificate. You need to generate this hash and include it at the end of your SMS messages.

Here's how to generate the hash:

### 1. Get Your App's Signing Certificate Signature (Base64)

You can get the signature using the `keytool` command. You will need to know the path to your keystore file and the alias of your key.

For a debug build, the keystore is usually located at `~/.android/debug.keystore` with the alias `androiddebugkey` and password `android`.

```bash
keytool -exportcert -alias androiddebugkey -keystore ~/.android/debug.keystore | xxd -p | tr -d "[:space:]" | openssl dgst -sha256 -binary | openssl base64 | cut -c1-11
```

For a release build, replace `~/.android/debug.keystore` and `androiddebugkey` with the path to your release keystore and your release key alias.

### 2. A Note on the Hash Generation

The command above is a one-liner to generate the hash. It takes the certificate, converts it to hex, pipes it to `openssl` to generate the SHA-256 hash, then Base64 encodes it and takes the first 11 characters.

**It is crucial that you use the same signing certificate for the app that you publish as you do for generating the hash.** If the hash in the SMS does not match the signature of the app, the SMS will not be retrieved.
