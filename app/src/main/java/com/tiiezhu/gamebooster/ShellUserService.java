package com.tiiezhu.gamebooster;

import android.os.Binder;
import android.os.Parcel;
import android.os.Process;
import android.os.RemoteException;

/**
 * UserService minimal untuk Shizuku.bindUserService (jalan di proses uid 2000).
 * Menggunakan Binder.onTransact langsung tanpa file AIDL tambahan.
 */
public class ShellUserService extends Binder {
    public static final int TX_PING_UID = FIRST_CALL_TRANSACTION + 1;
    public static final int TX_DESTROY = FIRST_CALL_TRANSACTION + 2;

    public ShellUserService() {
    }

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code == TX_PING_UID) {
            reply.writeNoException();
            reply.writeInt(Process.myUid());
            reply.writeInt(Process.myPid());
            return true;
        }
        if (code == TX_DESTROY) {
            reply.writeNoException();
            System.exit(0);
            return true;
        }
        return super.onTransact(code, data, reply, flags);
    }
}
