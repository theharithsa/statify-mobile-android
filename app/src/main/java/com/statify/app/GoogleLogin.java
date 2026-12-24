package com.statify.app;

import android.app.Activity;
import android.content.Context;
import androidx.credentials.*;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.TaskExecutors;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.GoogleAuthProvider;

/** Uses Google's explicit account chooser. Credential data is never logged or persisted here. */
final class GoogleLogin {
    static Task<AuthCredential> choose(Activity activity) {
        TaskCompletionSource<AuthCredential> result = new TaskCompletionSource<>();
        try {
            String webClientId = activity.getString(R.string.default_web_client_id);
            GetCredentialRequest request = new GetCredentialRequest.Builder()
                    .addCredentialOption(new GetSignInWithGoogleOption.Builder(webClientId).build()).build();
            CredentialManager.create(activity).getCredentialAsync(activity, request, null,
                    TaskExecutors.MAIN_THREAD, new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                        @Override public void onResult(GetCredentialResponse response) {
                            Credential credential = response.getCredential();
                            if (!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
                                result.trySetException(new IllegalStateException("Google account required."));
                                return;
                            }
                            try {
                                GoogleIdTokenCredential google = GoogleIdTokenCredential.createFrom(credential.getData());
                                result.trySetResult(GoogleAuthProvider.getCredential(google.getIdToken(), null));
                            } catch (Exception invalid) {
                                result.trySetException(new IllegalStateException("Google sign-in failed."));
                            }
                        }
                        @Override public void onError(GetCredentialException error) {
                            result.trySetException(error);
                        }
                    });
        } catch (RuntimeException error) {
            result.trySetException(error);
        }
        return result.getTask();
    }

    static void clear(Context app) {
        try {
            CredentialManager.create(app).clearCredentialStateAsync(new ClearCredentialStateRequest(),
                    null, TaskExecutors.MAIN_THREAD, new CredentialManagerCallback<Void, ClearCredentialException>() {
                        @Override public void onResult(Void result) {}
                        @Override public void onError(ClearCredentialException error) {}
                    });
        } catch (RuntimeException unavailable) {
            // Firebase sign-out still holds. The next sign-in always prompts for an account.
        }
    }
}
