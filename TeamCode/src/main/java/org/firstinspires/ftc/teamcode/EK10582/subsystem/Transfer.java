package org.firstinspires.ftc.teamcode.EK10582.subsystem;

import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.GOPOSITION;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.PUSHPOSITION;
import org.firstinspires.ftc.robotcore.external.Telemetry;

public class Transfer extends Subsystem{

    private double targetPosition = Double.NaN;
    public boolean activeTransfer;


    public void init(boolean isAuton) {
        targetPosition = Double.NaN;
        Robot.getInstance().transferServo.setPosition(GOPOSITION);
        activeTransfer = false;
    }

    public void update(boolean isAuton) {

        if (activeTransfer) {
            Robot.getInstance().transferServo.setPosition(PUSHPOSITION);
        }
        else {
            Robot.getInstance().transferServo.setPosition(GOPOSITION);
        }
    }

    public void stop() {
        Robot.getInstance().transferServo.setPosition(GOPOSITION);
    }

    public void printToTelemetry(Telemetry telemetry) {
        telemetry.addData("Transfer State: ", Robot.getInstance().transferServo.getPosition());
    }

}






