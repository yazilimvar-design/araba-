package me.aap.fermata.privileged;

import android.content.Context;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.annotation.WorkerThread;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.muntashirakon.adb.AbsAdbConnectionManager;
import io.github.muntashirakon.adb.AdbStream;
import io.github.muntashirakon.adb.android.AdbMdns;
import me.aap.utils.log.Log;

/**
 * The phone's own wireless debugging (Android 11+), reached only over the loopback address.
 * Uses libadb-android; the ports are found through the local mDNS announcements.
 */
@RequiresApi(Build.VERSION_CODES.R)
final class AdbChannel implements PrivilegedChannel {
	static final String LOCALHOST = "127.0.0.1";
	private static final String PREFS = "boreal_adb";
	private static final String PAIRED = "paired";
	private static final long DISCOVERY_SECONDS = 10;
	private static final long COMMAND_SECONDS = 60;

	private final Manager manager;
	private final ScheduledExecutorService watchdog = Executors.newSingleThreadScheduledExecutor();

	private AdbChannel(Manager manager) {
		this.manager = manager;
	}

	static boolean isPaired(Context context) {
		return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(PAIRED, false);
	}

	/** @param port the pairing port shown by the system, not the connection port. */
	@WorkerThread
	static void pair(Context context, int port, String code) throws Exception {
		try (Manager m = new Manager(identity(context))) {
			m.pair(LOCALHOST, port, code);
		}
		context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(PAIRED, true)
				.apply();
	}

	@WorkerThread
	@NonNull
	static AdbChannel connect(Context context) throws IOException {
		int port = discoverConnectPort(context);
		Manager m = new Manager(identity(context));
		boolean connected = false;
		try {
			m.setTimeout(15, TimeUnit.SECONDS);
			m.setThrowOnUnauthorised(true);
			if (!m.connect(LOCALHOST, port) && !m.isConnected()) {
				throw new IOException("Wireless debugging did not answer");
			}
			connected = true;
			return new AdbChannel(m);
		} catch (IOException e) {
			throw e;
		} catch (Exception e) {
			throw new IOException("Pair with wireless debugging again", e);
		} finally {
			if (!connected) {
				try {
					m.disconnect();
				} catch (IOException ignored) {
					// Nothing was opened.
				}
			}
		}
	}

	private static AdbIdentity identity(Context context) throws IOException {
		try {
			return AdbIdentity.load(new File(context.getFilesDir(), "adb_identity"));
		} catch (java.security.GeneralSecurityException e) {
			throw new IOException(e);
		}
	}

	private static int discoverConnectPort(Context context) throws IOException {
		AtomicInteger found = new AtomicInteger(-1);
		CountDownLatch latch = new CountDownLatch(1);
		AdbMdns mdns = new AdbMdns(context, AdbMdns.SERVICE_TYPE_TLS_CONNECT, (host, port) -> {
			if (port > 0) {
				found.set(port);
				latch.countDown();
			}
		});
		mdns.start();
		try {
			if (!latch.await(DISCOVERY_SECONDS, TimeUnit.SECONDS)) {
				throw new IOException("Wireless debugging is off");
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException(e);
		} finally {
			mdns.stop();
		}
		return found.get();
	}

	@NonNull
	@Override
	public String run(@NonNull ShellCommand command) throws IOException {
		try {
			AdbStream stream = manager.openStream("shell:" + command.line() + " 2>&1");
			ScheduledFuture<?> timeout =
					watchdog.schedule(this::close, COMMAND_SECONDS, TimeUnit.SECONDS);
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			try (InputStream in = stream.openInputStream()) {
				byte[] buffer = new byte[4096];
				for (int n; (n = in.read(buffer)) != -1; ) {
					if (out.size() < 65536) out.write(buffer, 0, n);
				}
			} catch (IOException e) {
				// The library reports the normal end of a command this way too.
				if (!stream.isClosed()) throw e;
			} finally {
				timeout.cancel(false);
				stream.close();
			}
			if (!manager.isConnected()) throw new IOException("Connection lost");
			return new String(out.toByteArray(), StandardCharsets.UTF_8);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException(e);
		}
	}

	@Override
	public void close() {
		watchdog.shutdown();
		try {
			manager.disconnect();
		} catch (IOException e) {
			Log.d(e, "Closing wireless debugging failed");
		}
	}

	private static final class Manager extends AbsAdbConnectionManager {
		private final AdbIdentity identity;

		Manager(AdbIdentity identity) {
			this.identity = identity;
			setApi(Build.VERSION.SDK_INT);
		}

		@NonNull
		@Override
		protected PrivateKey getPrivateKey() {
			return identity.key;
		}

		@NonNull
		@Override
		protected Certificate getCertificate() {
			return identity.certificate;
		}

		@NonNull
		@Override
		protected String getDeviceName() {
			return "Boreal";
		}

		/** The default would destroy the stored key. */
		@Override
		public void close() throws IOException {
			disconnect();
		}
	}
}
