package org.firstinspires.ftc.teamcode.EK10582.teleop;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import org.firstinspires.ftc.teamcode.EK10582.EKLinear;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.Flower;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.Subsystem;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants;

@TeleOp(name="New Drive")
public class Drive extends EKLinear {

    @Override
    public void runOpMode() {
        waitForStart();

        while (opModeIsActive()) {
            //drive
            robot.mecanumDrive.lx = driverStation.getLeftStickX();
            robot.mecanumDrive.ly = driverStation.getLeftStickY();
            robot.mecanumDrive.rx = driverStation.getRightStickX();

            //slowmode
            if (driverStation.getA1()) {
                if (robot.mecanumDrive.slowMode == 0.5)
                    robot.mecanumDrive.slowMode = 0.8;
                else
                    robot.mecanumDrive.slowMode = 0.5;
            }

            // mega shot: runs while driver 2 holds Y
            robot.turret.turretMega = driverStation.gamepad2.y;

            // while mega is running it controls the intake, flywheel and transfer, so the buttons are ignored
            if (!robot.turret.turretMega) {
                robot.intake.activeIntake = driverStation.gamepad1.right_bumper;

                //driver 2 controls
                robot.intake.reverseIntake = driverStation.gamepad2.b;
                robot.turret.activeLaunch = driverStation.gamepad2.right_bumper;
                robot.turret.reverseLaunch = driverStation.gamepad2.left_bumper;

                robot.transfer.transfer = driverStation.gamepad1.right_bumper;
            }

            // turret target goal
            if (driverStation.gamepad2.dpad_up) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.REDFRONT;
                robot.turret.onNoTarget();
            } else if (driverStation.gamepad2.dpad_down) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.REDBACK;
                robot.turret.onNoTarget();
            } else if (driverStation.gamepad2.dpad_left) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.BLUEBACK;
                robot.turret.onNoTarget();
            } else if (driverStation.gamepad2.dpad_right) {
                robot.turret.currentTargetGoal = SubsystemConstants.TrackingGoal.BLUEFRONT;
                robot.turret.onNoTarget();
            }

            if (driverStation.getA2()) {
                robot.flower.cycleState();
            }

            // Transfer toggle logic on LB1 press
            if (driverStation.getLB1()) {
                if (robot.transfer.activeTransfer) {
                    robot.transfer.activeTransfer = false;
                    robot.transfer.reverseTransfer = true;
                } else {
                    if (robot.transfer.reverseTransfer) {
                        robot.transfer.reverseTransfer = false;
                        robot.transfer.activeTransfer = true;
                    }
                }
            }

            robot.turret.turretRotationInput = driverStation.gamepad2.left_stick_x; // controls the spin
            if (driverStation.getLB2()) {
                robot.turret.cycleState();
            }

            telemetry.addData("Reset: ", driverStation.getReset());
            telemetry.addData("rawRB", gamepad2.right_bumper);

            // robot.update() MUST run every loop iteration outside of any conditional!
            robot.update();
        }
    }
}
