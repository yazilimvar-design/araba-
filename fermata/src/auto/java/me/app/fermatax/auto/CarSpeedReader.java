package me.app.fermatax.auto;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.support.car.Car;
import android.support.car.CarConnectionCallback;
import android.support.car.hardware.CarSensorEvent;
import android.support.car.hardware.CarSensorManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Map;

import me.aap.fermata.diagnostics.DiagnosticPriority;
import me.aap.fermata.diagnostics.android.AndroidDiagnosticsRuntime;
import me.aap.fermata.drive.CarSpeed;
import me.aap.utils.log.Log;

/** Listens to the speed of the car while Boreal is on its screen. Main thread. */
final class CarSpeedReader extends CarConnectionCallback
		implements CarSensorManager.OnSensorChangedListener {
	private final Handler handler = new Handler(Looper.getMainLooper());
	private final Context app;
	@Nullable private Car car;
	@Nullable private CarSensorManager sensors;
	private boolean told;

	CarSpeedReader(@NonNull Context ctx) {
		app = ctx.getApplicationContext();
	}

	void start() {
		if ((car != null) || !CarSpeed.isAllowed(app)) return;
		try {
			car = Car.createCar(app, this);
			car.connect();
		} catch (RuntimeException | LinkageError ex) {
			Log.d("No speed from the car: ", ex.getClass().getSimpleName());
			car = null;
		}
	}

	void stop() {
		Car c = car;
		CarSensorManager s = sensors;
		car = null;
		sensors = null;
		CarSpeed.forget();
		try {
			if (s != null) s.removeListener(this);
			if (c != null) c.disconnect();
		} catch (RuntimeException | LinkageError ignored) {
			// The car is gone already.
		}
	}

	@Override
	public void onConnected(Car connected) {
		handler.post(() -> {
			if ((car != connected) || (sensors != null)) return;
			String state;
			try {
				CarSensorManager s = (CarSensorManager) connected.getCarManager(Car.SENSOR_SERVICE);
				if ((s == null) || !s.isSensorSupported(CarSensorManager.SENSOR_TYPE_CAR_SPEED)) {
					state = "not_given";
				} else if (s.addListener(this, CarSensorManager.SENSOR_TYPE_CAR_SPEED,
						CarSensorManager.SENSOR_RATE_UI)) {
					sensors = s;
					state = "listening";
				} else {
					state = "refused";
				}
			} catch (Exception | LinkageError ex) {
				state = ex.getClass().getSimpleName();
			}
			record(state);
		});
	}

	@Override
	public void onDisconnected(Car connected) {
		handler.post(CarSpeed::forget);
	}

	@Override
	public void onSensorChanged(CarSensorManager manager, CarSensorEvent event) {
		if ((event == null) || (event.sensorType != CarSensorManager.SENSOR_TYPE_CAR_SPEED)) return;
		CarSpeed.tell(event.getCarSpeedData().carSpeed, SystemClock.elapsedRealtime());
		if (told) return;
		told = true;
		record("first_value");
	}

	private static void record(String state) {
		AndroidDiagnosticsRuntime.get().recordEssential("drive", "car_speed", DiagnosticPriority.STATE,
				null, Map.of("state", state));
	}
}
