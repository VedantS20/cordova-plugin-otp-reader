package com.example;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.util.Log;

import com.google.android.gms.auth.api.phone.SmsRetriever;
import com.google.android.gms.auth.api.phone.SmsRetrieverClient;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Status;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;

import org.apache.cordova.CallbackContext;
import org.apache.cordova.CordovaPlugin;
import org.apache.cordova.PluginResult;
import org.json.JSONArray;
import org.json.JSONException;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OtpRetriever extends CordovaPlugin {

    private static final String TAG = "OtpRetriever";
    private CallbackContext callbackContext;
    private BroadcastReceiver smsReceiver;

    @Override
    public boolean execute(String action, JSONArray args, CallbackContext callbackContext) throws JSONException {
        if (action.equals("start")) {
            this.callbackContext = callbackContext;
            startSmsRetriever();
            return true;
        }
        return false;
    }

    private void startSmsRetriever() {
        SmsRetrieverClient client = SmsRetriever.getClient(this.cordova.getActivity().getApplicationContext());
        Task<Void> task = client.startSmsRetriever();

        task.addOnSuccessListener(new OnSuccessListener<Void>() {
            @Override
            public void onSuccess(Void aVoid) {
                Log.d(TAG, "SMS Retriever started");
                registerSmsReceiver();
            }
        });

        task.addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(Exception e) {
                Log.e(TAG, "Failed to start SMS Retriever", e);
                callbackContext.error("Failed to start SMS Retriever: " + e.getMessage());
            }
        });
    }

    private void registerSmsReceiver() {
        smsReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (SmsRetriever.SMS_RETRIEVED_ACTION.equals(intent.getAction())) {
                    Bundle extras = intent.getExtras();
                    Status status = (Status) extras.get(SmsRetriever.EXTRA_STATUS);

                    switch (status.getStatusCode()) {
                        case CommonStatusCodes.SUCCESS:
                            String message = (String) extras.get(SmsRetriever.EXTRA_SMS_MESSAGE);
                            Log.d(TAG, "Retrieved SMS: " + message);
                            extractOtpFromMessage(message);
                            break;
                        case CommonStatusCodes.TIMEOUT:
                            Log.d(TAG, "SMS Retriever timed out");
                            callbackContext.error("SMS Retriever timed out.");
                            break;
                    }
                }
            }
        };

        IntentFilter intentFilter = new IntentFilter(SmsRetriever.SMS_RETRIEVED_ACTION);
        this.cordova.getActivity().registerReceiver(smsReceiver, intentFilter);
    }

    private void extractOtpFromMessage(String message) {
        if (message == null) {
            callbackContext.error("SMS message is null");
            return;
        }

        // The OTP is usually a 4-8 digit number.
        Pattern p = Pattern.compile("(\\d{4,8})");
        Matcher m = p.matcher(message);
        if (m.find()) {
            String otp = m.group(1);
            Log.d(TAG, "OTP found: " + otp);
            PluginResult result = new PluginResult(PluginResult.Status.OK, otp);
            callbackContext.sendPluginResult(result);
        } else {
            Log.d(TAG, "Could not extract OTP from message.");
            callbackContext.error("Could not extract OTP from message.");
        }
        unregisterSmsReceiver();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        unregisterSmsReceiver();
    }

    private void unregisterSmsReceiver() {
        if (smsReceiver != null) {
            try {
                this.cordova.getActivity().unregisterReceiver(smsReceiver);
                smsReceiver = null;
                Log.d(TAG, "SMS receiver unregistered");
            } catch (Exception e) {
                Log.e(TAG, "Error unregistering SMS receiver", e);
            }
        }
    }
}
