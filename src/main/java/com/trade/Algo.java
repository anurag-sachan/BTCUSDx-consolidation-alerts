package com.trade;

import java.util.Date;
import java.util.List;
import java.io.IOException;
import java.time.LocalDateTime;

public class Algo {
    public static void main(String[] args) throws Exception { 
        while (true) {
            Date date=new Date();
            System.out.printf("-------------- %s --------------\n",date);
            try{
                int min = LocalDateTime.now().getMinute();
                if(min==13 || min==28 || min==43 || min==58) logic();
                Thread.sleep(20000);
            }catch(Exception e){
                System.err.println(e);
                System.out.println("Error running iceberg. Retrying!");
                Thread.sleep(20000);
            }
        }
    }

    public static void logic() throws Exception{
        if(consolidation()){
            System.out.println("BTC consolidation");
            Alerts.sendEmail(LocalDateTime.now().toString());
        }
        Thread.sleep(840000);
    }

    public static boolean consolidation() throws IOException{
        MatchTrader mt=new MatchTrader();
        List<String[]> list=mt.OHLC();
        return (Float.parseFloat(list.get(list.size()-2)[1])>=Float.parseFloat(list.get(list.size()-1)[1]) && Float.parseFloat(list.get(list.size()-2)[0])<=Float.parseFloat(list.get(list.size()-1)[0]));
    }
}
