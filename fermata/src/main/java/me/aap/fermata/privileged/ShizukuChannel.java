package me.aap.fermata.privileged;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import me.aap.utils.log.Log;
import rikka.shizuku.Shizuku;

/** Shell rights lent by the separate Shizuku app, through a small user service of our own. */
public final class ShizukuChannel implements PrivilegedChannel {
	private final Shizuku.UserServiceArgs args;
	private final ServiceConnection connection;
	private final IBinder binder;

	private ShizukuChannel(Shizuku.UserServiceArgs args, ServiceConnection connection,
			IBinder binder) {
		this.args = args;
		this.connection = connection;
		this.binder = binder;
	}

	public static boolean isRunning() {
		try {
			return Shizuku.pingBinder() && !Shizuku.isPreV11();
		} catch (RuntimeException e) {
			return false;
		}
	}

	public static boolean isReady() {
		try {
			return isRunning() &&
					(Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED);
		} catch (RuntimeException e) {
			return false;
		}
	}

	/** Shows Shizuku's own consent dialog. */
	public static void requestPermission(int requestCode) {
		if (isRunning()) Shizuku.requestPermission(requestCode);
	}

	@WorkerThread
	@NonNull
	static ShizukuChannel connect(Context app) throws IOException {
		var args = new Shizuku.UserServiceArgs(
				new ComponentName(app.getPackageName(), ShizukuShellService.class.getName()))
				.daemon(false).processNameSuffix("shell").version(1);
		var found = new AtomicReference<IBinder>();
		var latch = new CountDownLatch(1);
		ServiceConnection connection = new ServiceConnection() {
			@Override
			public void onServiceConnected(ComponentName name, IBinder service) {
				found.set(service);
				latch.countDown();
			}

			@Override
			public void onServiceDisconnected(ComponentName name) {
			}
		};
		try {
			Shizuku.bindUserService(args, connection);
			if (!latch.await(15, TimeUnit.SECONDS) || (found.get() == null)) {
				unbind(args, connection);
				throw new IOException("Shizuku did not answer");
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException(e);
		} catch (RuntimeException e) {
			throw new IOException("Shizuku is not available", e);
		}
		return new ShizukuChannel(args, connection, found.get());
	}

	@NonNull
	@Override
	public String run(@NonNull ShellCommand command) throws IOException {
		Parcel data = Parcel.obtain();
		Parcel reply = Parcel.obtain();
		try {
			data.writeString(command.type().name());
			data.writeStringArray(command.args());
			if (!binder.transact(ShizukuShellService.RUN, data, reply, 0)) {
				throw new IOException("Shizuku service refused");
			}
			reply.readException();
			String out = reply.readString();
			return (out == null) ? "" : out;
		} catch (RemoteException | RuntimeException e) {
			throw new IOException("Shizuku command failed", e);
		} finally {
			data.recycle();
			reply.recycle();
		}
	}

	@Override
	public void close() {
		unbind(args, connection);
	}

	private static void unbind(Shizuku.UserServiceArgs args, ServiceConnection connection) {
		try {
			Shizuku.unbindUserService(args, connection, true);
		} catch (RuntimeException e) {
			Log.d(e, "Shizuku unbind failed");
		}
	}
}
