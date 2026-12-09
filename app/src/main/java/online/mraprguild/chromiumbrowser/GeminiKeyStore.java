package online.mraprguild.chromiumbrowser;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Encrypts the user's Gemini key with an Android Keystore AES-GCM key. */
final class GeminiKeyStore {
    private static final String PREFS="gemini_secure", CIPHER="api_cipher", IV="api_iv", ALIAS="mraprguild_gemini_aes";
    private GeminiKeyStore(){}
    private static SecretKey secretKey() throws Exception {
        KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
        if(store.containsAlias(ALIAS))return (SecretKey)store.getKey(ALIAS,null);
        KeyGenerator generator=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());
        return generator.generateKey();
    }
    static void save(Context context,String apiKey) throws Exception {
        Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,secretKey());byte[] encrypted=cipher.doFinal(apiKey.getBytes(java.nio.charset.StandardCharsets.UTF_8));SharedPreferences p=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);p.edit().putString(CIPHER,Base64.encodeToString(encrypted,Base64.NO_WRAP)).putString(IV,Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP)).apply();
    }
    static String load(Context context){
        try{SharedPreferences p=context.getSharedPreferences(PREFS,Context.MODE_PRIVATE);String encrypted=p.getString(CIPHER,null),iv=p.getString(IV,null);if(encrypted==null||iv==null)return null;Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,secretKey(),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));return new String(cipher.doFinal(Base64.decode(encrypted,Base64.NO_WRAP)),java.nio.charset.StandardCharsets.UTF_8);}catch(Exception ignored){return null;}
    }
    static boolean hasKey(Context context){String key=load(context);return key!=null&&!key.isEmpty();}
    static void clear(Context context){context.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().clear().apply();try{KeyStore store=KeyStore.getInstance("AndroidKeyStore");store.load(null);if(store.containsAlias(ALIAS))store.deleteEntry(ALIAS);}catch(Exception ignored){}}
}
