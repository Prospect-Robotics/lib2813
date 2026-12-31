/*
Copyright 2025-2026 Prospect Robotics SWENext Club

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package com.team2813.lib2813.testing;

import static com.google.common.truth.Truth.assertThat;

import com.team2813.lib2813.control.ControlMode;
import com.team2813.lib2813.control.Motor;
import org.wpilib.system.RobotController;
import org.wpilib.units.Units;
import org.wpilib.units.measure.Voltage;

/**
 * A fake implementation of {@link Motor}; used for testing.
 *
 * <p>This class simulates motor behavior by storing the most recent control mode and demand value.
 * It also includes methods that make it easier to verify the current state of the motor.
 *
 * @since 2.0.0
 */
public class FakeMotor implements Motor {
  private boolean isStopped = true;
  private boolean inverted = false;
  private double throttle = 0.0f;

  /**
   * Gets the current voltage being applied to the motor.
   *
   * @return applied voltage.
   * @throws IllegalStateException if the motor's control mode is not {@link ControlMode#VOLTAGE}.
   */
  public Voltage getMotorVoltage() {
    double voltage = throttle * RobotController.getBatteryVoltage();
    return Voltage.ofBaseUnits(voltage, Units.Volts);
  }

  @Override
  public void stopMotor() {
    throttle = 0;
    isStopped = true;
  }

  /**
   * Assert that the motor is stopped.
   *
   * @throws AssertionError if the motor is running.
   */
  public final void assertIsStopped() {
    assertThat(isStopped).isTrue();
  }

  /**
   * {@inheritDoc}
   *
   * @throws AssertionError if the throttle is not in the range [-1, 1].
   */
  @Override
  public void setThrottle(double throttle) {
    if (throttle >= 0) {
      assertThat(throttle).isAtMost(1.01);
    } else {
      assertThat(throttle).isAtLeast(-1.01);
    }
    this.throttle = throttle;
    isStopped = throttleEssentiallyZero();
  }

  @Override
  public void setVoltage(double voltage) {
    double batteryVoltage = RobotController.getBatteryVoltage();
    if (voltage > 0) {
      assertThat(voltage).isAtMost(batteryVoltage * 1.01);
    } else {
      assertThat(voltage).isAtLeast(batteryVoltage * -1.01);
    }
    throttle = Math.clamp(voltage / batteryVoltage, -1, 1);
    isStopped = throttleEssentiallyZero();
  }

  /** Gets the value of the motor for the given control mode. */
  public double get(ControlMode controlMode) {
    return switch (controlMode) {
      case THROTTLE -> throttle;
      case VOLTAGE -> throttle * RobotController.getBatteryVoltage();
    };
  }

  @Override
  public double getThrottle() {
    return throttle;
  }

  @Override
  public void setInverted(boolean isInverted) {
    inverted = isInverted;
  }

  @Override
  public boolean getInverted() {
    return inverted;
  }

  private boolean throttleEssentiallyZero() {
    return Math.abs(throttle) <= 0.0001;
  }
}
