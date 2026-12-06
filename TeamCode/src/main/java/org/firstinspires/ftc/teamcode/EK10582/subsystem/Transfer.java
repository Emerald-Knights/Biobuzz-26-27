package org.firstinspires.ftc.teamcode.EK10582.subsystem;

import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.GOPOSITION;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.STOPPOSITION;
import com.acmerobotics.dashboard.config.Config;

import org.firstinspires.ftc.robotcore.external.Telemetry;

@Config
public class Transfer extends Subsystem{

    //All three speeds go from 0 (stopped) to 1 (full speed) and can be changed on FTC Dashboard

    //forward: feeding balls into the flywheel once it is at speed
    public static double feedSpeed = 0.9;

    //backward while the intake is pulling balls in (Y in TeleOp)
    public static double transferSpeedWithIntake = 0.9;

    //backward the rest of the time (B in TeleOp)
    public static double transferSpeed = 0.6;

    public boolean activeTransfer;
    public boolean reverseTransfer;
    public boolean transfer;
    public double power = 0;


    public void init(boolean isAuton) {
        activeTransfer = true;
        reverseTransfer = false;
        //servo off at the start of every op mode, even if the last op mode ended with it on
        transfer = false;
    }

    public void update(boolean isAuton) {
        //true while the intake is pulling balls in
        boolean intaking = Robot.getInstance().intake.activeIntake;

        if (activeTransfer) {
            //forward = feeding the flywheel
            power = feedSpeed;
        } else if (reverseTransfer) {
            //backward: faster while intaking, slower the rest of the time
            power = -(intaking ? transferSpeedWithIntake : transferSpeed);
        } else {
            power = 0.0;
        }

        if (transfer) {
            Robot.getInstance().transferServo.setPower(power);
        } else {
            Robot.getInstance().transferServo.setPower(0.0);
        }
    }

    public void stop() {
    }

    public void printToTelemetry(Telemetry telemetry) {
        telemetry.addData("Transfer State: ", Robot.getInstance().transferServo.getPower());
    }

}






