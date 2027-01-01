package com.seojaen.gdrive;

import android.app.Activity;
import android.app.PendingIntent;
import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.ClearTokenRequest;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.gms.common.api.Scope;
import java.util.Collections;

/**
 * 구글 드라이브 접근 허락 받기.
 * 앱에는 비밀값이 없습니다. 구글은 앱의 패키지 이름과 서명 지문(SHA-1)으로 이 앱을 알아봅니다.
 * 권한은 drive.file(이 앱이 만든 파일만) 하나입니다.
 */
@CapacitorPlugin(name = "GoogleDriveAuth")
public class GoogleDriveAuthPlugin extends Plugin {

    private static final String SCOPE = "https://www.googleapis.com/auth/drive.file";

    private ActivityResultLauncher<IntentSenderRequest> launcher;
    private PluginCall pending;

    @Override
    public void load() {
        launcher = bridge.registerForActivityResult(new ActivityResultContracts.StartIntentSenderForResult(), this::onResult);
    }

    /** interactive=false: 이미 허락했을 때만 토큰을 돌려주고, 아니면 NEED_LOGIN */
    @PluginMethod
    public void authorize(final PluginCall call) {
        final boolean interactive = Boolean.TRUE.equals(call.getBoolean("interactive", false));
        AuthorizationRequest request = AuthorizationRequest.builder()
            .setRequestedScopes(Collections.singletonList(new Scope(SCOPE)))
            .build();
        Identity.getAuthorizationClient(getContext())
            .authorize(request)
            .addOnSuccessListener((result) -> {
                if (!result.hasResolution()) {
                    finish(call, result);
                    return;
                }
                PendingIntent intent = result.getPendingIntent();
                if (!interactive || intent == null) {
                    call.reject("로그인이 필요합니다", "NEED_LOGIN");
                    return;
                }
                if (pending != null) {
                    pending.reject("로그인을 새로 시작했습니다", "CANCELED");
                }
                pending = call;
                try {
                    launcher.launch(new IntentSenderRequest.Builder(intent.getIntentSender()).build());
                } catch (RuntimeException e) {
                    pending = null;
                    fail(call, e);
                }
            })
            .addOnFailureListener((e) -> fail(call, e));
    }

    /** 만료된 토큰을 기기의 임시 저장에서 지움 */
    @PluginMethod
    public void clearToken(final PluginCall call) {
        String token = call.getString("token");
        if (token == null || token.isEmpty()) {
            call.resolve();
            return;
        }
        Identity.getAuthorizationClient(getContext())
            .clearToken(ClearTokenRequest.builder().setToken(token).build())
            .addOnCompleteListener((task) -> call.resolve());
    }

    private void onResult(ActivityResult result) {
        PluginCall call = pending;
        pending = null;
        if (call == null) {
            return;
        }
        // 서명 지문이 등록되지 않은 경우도 여기서 오류로 알려 주므로, 취소로 넘기기 전에 먼저 읽어 봄
        if (result.getData() == null) {
            call.reject("로그인 창을 닫았습니다", "CANCELED");
            return;
        }
        try {
            finish(call, Identity.getAuthorizationClient(getContext()).getAuthorizationResultFromIntent(result.getData()));
        } catch (ApiException e) {
            if (result.getResultCode() == Activity.RESULT_CANCELED && e.getStatusCode() != CommonStatusCodes.DEVELOPER_ERROR) {
                call.reject("로그인 창을 닫았습니다", "CANCELED");
            } else {
                fail(call, e);
            }
        }
    }

    private void finish(PluginCall call, AuthorizationResult result) {
        String token = result.getAccessToken();
        if (token == null) {
            call.reject("로그인이 필요합니다", "NEED_LOGIN");
            return;
        }
        JSObject out = new JSObject();
        out.put("accessToken", token);
        call.resolve(out);
    }

    private void fail(PluginCall call, Exception e) {
        String code = "FAILED";
        if (e instanceof ApiException) {
            int status = ((ApiException) e).getStatusCode();
            if (status == CommonStatusCodes.DEVELOPER_ERROR) {
                code = "DEVELOPER_ERROR";
            } else if (status == CommonStatusCodes.NETWORK_ERROR) {
                code = "NETWORK";
            } else if (status == CommonStatusCodes.CANCELED) {
                code = "CANCELED";
            }
        }
        call.reject(e.getMessage() == null ? code : e.getMessage(), code);
    }
}
