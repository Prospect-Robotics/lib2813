/*
Copyright 2023-2026 Prospect Robotics SWENext Club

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
package com.team2813.lib2813.subsystems;

import static org.wpilib.units.Units.Rotations;

import com.team2813.lib2813.control.ControlMode;
import com.team2813.lib2813.control.Encoder;
import com.team2813.lib2813.control.Motor;
import com.team2813.lib2813.control.PIDMotor;
import java.util.Objects;
import java.util.function.Supplier;
import org.wpilib.command2.Command;
import org.wpilib.command2.InstantCommand;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.hardware.motor.MotorController;
import org.wpilib.math.controller.PIDController;
import org.wpilib.telemetry.Telemetry;
import org.wpilib.telemetry.TelemetryLoggable;
import org.wpilib.telemetry.TelemetryTable;
import org.wpilib.tunable.TunableRegistry;
import org.wpilib.units.AngleUnit;
import org.wpilib.units.Units;
import org.wpilib.units.measure.Angle;

/**
 * Defines a generic subsystem comprising a motor and encoder.
 *
 * <p>MotorSubsystem supports a dual operation mode:
 *
 * <ul>
 *   <li><b>PID Mode</b> - the user set a destination position (aka "setpoint") and the motor
 *       subsystem engages a PID Controller to drive the motor to that setpoint.
 *   <li><b>Direct User Input Mode</b> - the subsystem responds to direct input from the user (i.e.,
 *       voltage or duty cycle).
 * </ul>
 *
 * <p>The <b>PID Mode</b> is enabled by calling {@link #setSetpoint(T)}. The subsystem starts moving
 * toward the setpoint and maintains position at the setpoint under the control of the PID
 * controller. The motor system's {@link #isEnabled()} returns {@code true}.
 *
 * <p>The <b>Direct User Input Mode</b> is activated when the user calls the {@link
 * Motor#setVoltage(double)} or {@link Motor#setThrottle(double)} method on the {@link #motor}
 * field. The PID Mode is interrupted and disengaged, and {@link #isEnabled()} returns {@code
 * false}. It can be re-engaged with the {@link #enable()} method and will resume movement toward
 * setpoint.
 *
 * <p>This is a generic class typed on a type that implements {@code Supplier<Angle>>}. Often that
 * type is an enum type defined in the subclass of {@code MotorSubsystem}:
 *
 * <pre>{@code
 * public final class Elevator extends MotorSubsystem<Elevator.Position> {
 *
 *   public enum Position implements Supplier<Angle> {
 *     BOTTOM(-0.212500),
 *     TOP(16.358496);
 *
 *     private final Angle position;
 *
 *     Position(double position) {
 *       this.position = Rotations.of(position);
 *     }
 *
 *     @Override
 *     public Angle get() {
 *       return position;
 *     }
 *   }
 *
 *   public Elevator() {
 *     super(
 *         new MotorSubsystemConfiguration(createMotor())
 *             .controlMode(ControlMode.VOLTAGE)
 *             .acceptableError(1.7)
 *             .PID(0.2, 0.001, 0.001)
 *             .rotationUnit(Units.Radians)
 *             .startingPosition(Position.TOP));
 *   }
 * }
 * }</pre>
 *
 * @param <T> the type of the {@link Supplier<Angle>} used to specify setpoints.
 */
public abstract class MotorSubsystem<T extends Supplier<Angle>> extends SubsystemBase {
  protected final ControlledMotor motor;
  protected final Encoder encoder;
  protected final ControlMode controlMode;
  protected final AngleUnit rotationUnit;
  private final PIDController controller;
  private final boolean logPeriodically;

  private boolean pidControlEnabled;
  private boolean calledSuperLogTo = false;

  protected MotorSubsystem(MotorSubsystemConfiguration config) {
    controller = config.controller;
    controller.setTolerance(config.acceptableError);
    controller.setSetpoint(config.startingPosition);
    motor = new ControlledMotor(config.motor);
    encoder = config.encoder;
    controlMode = config.controlMode;
    rotationUnit = config.rotationUnit;
    logPeriodically = config.logPeriodically;

    TunableRegistry.publish("/" + getName() + "/controller", controller);
  }

  /**
   * Sets the desired setpoint to the provided value, and enables the PID control.
   *
   * @param position the position to go to.
   */
  public final void setSetpoint(T position) {
    pidControlEnabled = true;
    double setpoint = position.get().in(rotationUnit);
    controller.setSetpoint(setpoint);
  }

  /**
   * Returns a command that sets the desired setpoint to the provided value.
   *
   * @param setpoint the position to go to.
   * @since 2.0.0
   */
  public final Command setSetpointCommand(T setpoint) {
    return new InstantCommand(() -> this.setSetpoint(setpoint), this);
  }

  /** Returns the current setpoint as an angle. */
  public final Angle getSetpoint() {
    return rotationUnit.of(controller.getSetpoint());
  }

  /** Determines if the motor is at the current setpoint, within the acceptable error. */
  public final boolean atPosition() {
    return controller.atSetpoint();
  }

  /**
   * Engages the PID controller.
   *
   * <p>The motor voltage will be periodically updated to move the motor towards the current
   * setpoint.
   *
   * <p>If this method is called after the motor drive toward setpoint was interrupted by user
   * interruption, the motor will resume its movement towards the last set setpoint.
   */
  public final void enable() {
    pidControlEnabled = true;
  }

  /**
   * Returns whether the PID controller is engaged.
   *
   * <p>When the PID controller is engaged, the motor system is moving toward the user-specified
   * setpoint position (set via {@link #setSetpoint(T)}), or, if it has already reached the
   * setpoint, is maintaining that position.
   *
   * @return Whether the PID controller is engaged.
   */
  public final boolean isEnabled() {
    return pidControlEnabled;
  }

  /**
   * Stops the motor.
   *
   * <p>The motor voltage will be set to zero, and the motor will not adjust to move towards the
   * current setpoint.
   *
   * @since 2.0.0
   */
  public final void stopMotor() {
    motor.stopMotor();
  }

  /**
   * Returns a command that stops the motor.
   *
   * @since 2.0.0
   */
  public final Command stopMotorCommand() {
    return new InstantCommand(this::stopMotor, this);
  }

  /**
   * Extension point that allows subclasses to clamp the output.
   *
   * <p>The default implementation returns the provided value.
   *
   * @param output Output provided by the PID controller.
   * @return Output to provide to the motor.
   * @see Math#clamp(double, double, double)
   * @since 2.0.0
   */
  protected double clampOutput(double output) {
    return output;
  }

  /**
   * Returns the current position of the motor subsystem in the units specified by rotationUnit.
   * This position is used by the PID controller (when it is enabled) to determine if it is already
   * at position or needs to adjust the subsystem position to reach a user-specified setpoint.
   */
  protected final double getMeasurement() {
    return encoder.getPositionMeasure().in(rotationUnit);
  }

  /** Applies the PID output to the motor if this subsystem is enabled. */
  @Override
  public void periodic() {
    if (pidControlEnabled) {
      double demand = controller.calculate(getMeasurement());
      controlMode.setOutput(motor, clampOutput(demand));
    }
    if (logPeriodically) {
      Telemetry.log(getName(), this);
    }
  }

  @Override
  public void logTo(TelemetryTable table) {
    if (!calledSuperLogTo) {
      super.logTo(table);
      calledSuperLogTo = true;
    }

    table.log("controller", controller);
    table.log("motor", motor);
    table.log("position", encoder.getPositionMeasure().in(Rotations));
    table.log("setpoint", getSetpoint().in(Rotations));
    table.log("atPosition", atPosition());
  }

  /** A configuration for a MotorSubsystem */
  public static class MotorSubsystemConfiguration {
    /** The default acceptable position error. */
    public static final double DEFAULT_ERROR = 5.0;

    /** The default starting position if one is not provided. */
    public static final double DEFAULT_STARTING_POSITION = 0.0;

    private ControlMode controlMode;
    private AngleUnit rotationUnit;
    private final Motor motor;
    private final Encoder encoder;
    private PIDController controller;
    private double acceptableError;
    private double startingPosition;
    private boolean logPeriodically = false;

    /**
     * Creates a new configuration for a MotorSubsystems. The default acceptable error is {@value
     * #DEFAULT_ERROR}, the PID constants are set to 0, and the starting position is {@value
     * #DEFAULT_STARTING_POSITION}
     *
     * @param motor the motor to control
     * @param encoder the encoder providing feedback
     */
    public MotorSubsystemConfiguration(Motor motor, Encoder encoder) {
      this.motor = Objects.requireNonNull(motor, "motor should not be null");
      this.encoder = Objects.requireNonNull(encoder, "encoder should not be null");
      controller = new PIDController(0, 0, 0);
      acceptableError = DEFAULT_ERROR;
      startingPosition = DEFAULT_STARTING_POSITION;
      controlMode = ControlMode.THROTTLE;
      rotationUnit = Units.Rotations;
    }

    /**
     * Creates a new config for MotorSubsystems using a motor that has a built-in encoder. The
     * default acceptable error is {@value #DEFAULT_ERROR}, the PID constants are set to 0, and the
     * starting position is {@value #DEFAULT_STARTING_POSITION}
     *
     * @param motor the integrated motor controller
     */
    public MotorSubsystemConfiguration(PIDMotor motor) {
      this(motor, motor);
    }

    /**
     * Sets the controller used to calculate the next value
     *
     * @param controller The PID controller
     * @return {@code this} for chaining
     */
    public MotorSubsystemConfiguration controller(PIDController controller) {
      this.controller = controller;
      return this;
    }

    /**
     * Sets the control mode to use when giving output to the motor. Defaults to {@link
     * ControlMode#THROTTLE}.
     *
     * @param controlMode The mode to use when controlling the motor
     * @return {@code this} for chaining
     * @throws IllegalArgumentException If {@code controlMode} is for positional control
     */
    public MotorSubsystemConfiguration controlMode(ControlMode controlMode) {
      this.controlMode = Objects.requireNonNull(controlMode, "controlMode should not be null");
      return this;
    }

    /**
     * Sets the PID constants for the controller
     *
     * @param p the proportional
     * @param i the integral
     * @param d the derivative
     * @return {@code this} for chaining
     */
    public MotorSubsystemConfiguration PID(double p, double i, double d) {
      controller.setPID(p, i, d);
      return this;
    }

    /**
     * Sets the initial setpoint of the controller
     *
     * @param startingPosition the initial setpoint
     * @return {@code this} for chaining
     */
    public MotorSubsystemConfiguration startingPosition(Angle startingPosition) {
      this.startingPosition = startingPosition.in(this.rotationUnit);
      return this;
    }

    /**
     * Sets the initial setpoint of the controller from the current value of a supplier.
     *
     * <p>This is provided to allow the subclass to define an {@code Enum} (that implements {@code
     * Supplier<Angle>}) which defines the supported positions of this subsystem.
     *
     * @param startingPositionSupplier supplier to use to get the initial setpoint
     * @return {@code this} for chaining
     */
    public MotorSubsystemConfiguration startingPosition(Supplier<Angle> startingPositionSupplier) {
      return startingPosition(startingPositionSupplier.get());
    }

    /**
     * Sets the acceptable position error.
     *
     * @param error the error which is considered tolerable for use with {@code }atPosition()}
     * @return {@code this} for chaining
     * @throws IllegalArgumentException If {@code error} is negative
     */
    public MotorSubsystemConfiguration acceptableError(double error) {
      if (error < 0) {
        throw new IllegalArgumentException("AcceptableError cannot be negative");
      }
      this.acceptableError = error;
      return this;
    }

    /**
     * Sets the unit to use for PID calculations
     *
     * @param rotationUnit the angle unit to use for calculations
     * @return {@code this} for chaining
     */
    public MotorSubsystemConfiguration rotationUnit(AngleUnit rotationUnit) {
      startingPosition = rotationUnit.convertFrom(startingPosition, this.rotationUnit);
      this.rotationUnit = rotationUnit;
      return this;
    }

    /**
     * Enables periodic logging via the Telemetry APIs.
     *
     * @since 3.0.0
     */
    public MotorSubsystemConfiguration logPeriodically() {
      this.logPeriodically = true;
      return this;
    }
  }

  /** A motor that is controlled by a subclass of {@link MotorSubsystem}. */
  protected final class ControlledMotor implements Motor, TelemetryLoggable {
    private final MotorController motor;

    private ControlledMotor(MotorController motor) {
      this.motor = motor;
    }

    @Override
    public void logTo(TelemetryTable table) {
      if (motor instanceof TelemetryLoggable m) {
        m.logTo(table);
      }
    }

    /**
     * {@inheritDoc}
     *
     * <p>Additionally, this method disables PID control of the subsystem. It <em>does not</em>
     * clamp the provided value.
     */
    @Override
    public void setThrottle(double throttle) {
      pidControlEnabled = false;
      motor.setThrottle(throttle);
    }

    /**
     * Stops the motor.
     *
     * <p>The motor voltage will be set to zero, and the motor will not adjust to move towards the
     * current setpoint.
     */
    @Override
    public void stopMotor() {
      pidControlEnabled = false;
      if (motor instanceof Motor m) {
        m.stopMotor();
      } else {
        motor.setThrottle(0);
      }
    }

    @Override
    public double getThrottle() {
      return motor.getThrottle();
    }

    @Override
    public void setInverted(boolean isInverted) {
      motor.setInverted(isInverted);
    }

    @Override
    public boolean getInverted() {
      return motor.getInverted();
    }
  }
}
