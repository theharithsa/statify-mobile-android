package com.statify.app;

import android.app.Activity;
import androidx.credentials.*;
import androidx.credentials.exceptions.CreateCredentialException;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.TaskExecutors;
import com.google.android.gms.tasks.Tasks;
import java.util.*;

/** The manager holds the wrapping secret. Firebase gets only a sealed key and commitments. */
final class PhoneMove {
    private PhoneMove(){}
    private static final String EMPTY_KEY="...........................................";
    private static final String PREFIX="Statify transfer ";
    private static String id(String uid)throws Exception{
        return PREFIX+LinkEnvelope.digest("statify.move.id.1/"+uid).substring(0,16);
    }
    private static String proof(String uid,String secret)throws Exception{
        WritingKeys.recovery(secret);
        return LinkEnvelope.digest("statify.move.proof.1/"+uid+"/"+secret);
    }
    private static String aad(String uid,String revision){return "statify.move.1/"+uid+"/"+revision;}

    static final class Offer {
        final String secret,revision;
        final Map<String,Object> wire=new HashMap<>();
        Offer(String user,String revision,String key)throws Exception{
            if(key.isEmpty()!=revision.isEmpty())throw new IllegalStateException();
            if(!key.isEmpty())WritingKeys.recovery(key);
            this.revision=revision;
            secret=WritingKeys.newRecoveryKey();
            String challenge=UUID.randomUUID().toString();
            String payload=challenge+":"+(key.isEmpty()?EMPTY_KEY:key);
            wire.put("revision",revision);
            wire.put("commitment",LinkEnvelope.digest(challenge));
            wire.put("locator",LinkEnvelope.digest(proof(user,secret)));
            wire.put("box",WritingKeys.seal(WritingKeys.recovery(secret),aad(user,revision),payload));
        }
    }

    static Task<Void> save(Activity activity,String user,String secret){
        TaskCompletionSource<Void> result=new TaskCompletionSource<>();
        try{
            CredentialManager.create(activity).createCredentialAsync(activity,
                new CreatePasswordRequest(id(user),secret),null,TaskExecutors.MAIN_THREAD,
                new CredentialManagerCallback<CreateCredentialResponse,CreateCredentialException>(){
                    @Override public void onResult(CreateCredentialResponse response){
                        if(response instanceof CreatePasswordResponse)result.trySetResult(null);
                        else result.trySetException(new IllegalStateException());
                    }
                    @Override public void onError(CreateCredentialException error){
                        result.trySetException(new IllegalStateException());
                    }
                });
        }catch(Exception failed){result.trySetException(new IllegalStateException());}
        return result.getTask();
    }

    static Task<String> choose(Activity activity,String user){
        TaskCompletionSource<String> result=new TaskCompletionSource<>();
        try{
            String account=id(user);
            GetCredentialRequest request=new GetCredentialRequest.Builder()
                .addCredentialOption(new GetPasswordOption(Collections.singleton(account),false)).build();
            CredentialManager.create(activity).getCredentialAsync(activity,request,null,TaskExecutors.MAIN_THREAD,
                new CredentialManagerCallback<GetCredentialResponse,GetCredentialException>(){
                    @Override public void onResult(GetCredentialResponse response){
                        Credential value=response.getCredential();
                        if(value instanceof PasswordCredential&&account.equals(((PasswordCredential)value).getId()))
                            result.trySetResult(((PasswordCredential)value).getPassword());
                        else result.trySetException(new IllegalStateException());
                    }
                    @Override public void onError(GetCredentialException error){
                        result.trySetException(new IllegalStateException());
                    }
                });
        }catch(Exception failed){result.trySetException(new IllegalStateException());}
        return result.getTask();
    }

    static Task<String> restore(LiveClient client,String user,String secret){
        Map<String,Object> request=new HashMap<>();
        try{
            request.put("proof",proof(user,secret));
            request.put("op","moveRead");
        }catch(Exception invalid){return Tasks.forException(new IllegalStateException());}
        return send(client,user,request).onSuccessTask(reply->{
            String revision=(String)reply.get("revision"),box=(String)reply.get("box");
            if(!current(client,user)||revision==null||box==null||box.length()!=148)
                throw new IllegalStateException();
            String payload=WritingKeys.open(WritingKeys.recovery(secret),aad(user,revision),box);
            if(payload.length()!=80||payload.charAt(36)!=':')throw new IllegalStateException();
            String challenge=payload.substring(0,36), key=payload.substring(37);
            if(!UUID.fromString(challenge).toString().equals(challenge)||
                    revision.isEmpty()!=EMPTY_KEY.equals(key))throw new IllegalStateException();
            if(!revision.isEmpty()){
                WritingKeys.recovery(key);
                // A lost claim response must not strand the new phone after the
                // one-time credential is consumed. Local access still needs admission.
                new WritingReturn(client.app,user).save(key);
            }
            request.put("op","moveClaim");
            request.put("challenge",challenge);
            return send(client,user,request).onSuccessTask(done->{
                if(!Boolean.TRUE.equals(done.get("replaced")))throw new IllegalStateException();
                return Tasks.forResult(revision.isEmpty()?"":key);
            });
        });
    }

    private static boolean current(LiveClient client,String user){
        return !client.ending&&user.equals(client.uid())&&!user.isEmpty()&&Agreement.current(client.prefs)
            &&!Agreement.existing(client.prefs);
    }
    private static Task<Map<String,Object>> send(LiveClient client,String user,Map<String,Object> request){
        if(!current(client,user))return LiveClient.failure("Sign in again.");
        return client.call(StatifyEndpoint.PAUSE_HISTORY,DeviceSync.request(client.app,user,request));
    }
}
