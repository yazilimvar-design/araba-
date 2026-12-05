package me.aap.fermata.privileged;

import android.content.Context;
import android.os.Binder;
import android.os.Parcel;
import android.os.RemoteException;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

/**
 * Runs inside the process Shizuku starts with shell rights. It answers only this app's own uid
 * and rebuilds every command through the {@link ShellCommand} allowlist.
 */
@Keep
public final class ShizukuShellService extends Binder {
	static final int RUN = FIRST_CALL_TRANSACTION;
	/** Fixed by Shizuku: stop the process. */
	private static final int DESTROY = 16777115;
	private final int appUid;

	@Keep
	public ShizukuShellService(Context context) {
		appUid = context.getApplicationInfo().uid;
	}

	@Override
	protected boolean onTransact(int code, @NonNull Parcel data, @Nullable Parcel reply, int flags)
			throws RemoteException {
		if (code == DESTROY) {
			int caller = getCallingUid();
			if ((caller == appUid) || (caller == android.os.Process.myUid())) System.exit(0);
			return true;
		}
		if ((code != RUN) || (reply == null)) return super.onTransact(code, data, reply, flags);
		if (getCallingUid() != appUid) throw new SecurityException("Unknown caller");
		try {
			ShellCommand command = ShellCommand.of(ShellCommand.Type.valueOf(data.readString()),
					data.createStringArray());
			String out = execute(command);
			reply.writeNoException();
			reply.writeString(out);
		} catch (Exception e) {
			reply.writeException(new IllegalStateException(e.getMessage()));
		}
		return true;
	}

	private static String execute(ShellCommand command) throws Exception {
		Process process = new ProcessBuilder(command.argv()).redirectErrorStream(true).start();
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (InputStream in = process.getInputStream()) {
			byte[] buffer = new byte[4096];
			for (int n; (n = in.read(buffer)) != -1; ) {
				if (out.size() < 65536) out.write(buffer, 0, n);
			}
		}
		if (!process.waitFor(60, TimeUnit.SECONDS)) process.destroy();
		return new String(out.toByteArray(), StandardCharsets.UTF_8);
	}
}
