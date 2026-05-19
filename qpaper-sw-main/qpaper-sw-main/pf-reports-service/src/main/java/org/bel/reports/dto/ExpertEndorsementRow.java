package org.bel.reports.dto;

public class ExpertEndorsementRow {

    private String qNoRange;
    private String expert1;
    private String expert2;
    private String expert3;
    private String expert4;

    public ExpertEndorsementRow() {}

    public ExpertEndorsementRow(String qNoRange,
                                String expert1,
                                String expert2,
                                String expert3,
                                String expert4) {
        this.qNoRange = qNoRange;
        this.expert1  = expert1;
        this.expert2  = expert2;
        this.expert3  = expert3;
        this.expert4  = expert4;
    }

    // Explicit getters — required by Apache BeanUtils / JasperReports
    public String getQNoRange() { return qNoRange; }
    public String getExpert1()  { return expert1;  }
    public String getExpert2()  { return expert2;  }
    public String getExpert3()  { return expert3;  }
    public String getExpert4()  { return expert4;  }

    // Setters
    public void setQNoRange(String qNoRange) { this.qNoRange = qNoRange; }
    public void setExpert1(String expert1)   { this.expert1  = expert1;  }
    public void setExpert2(String expert2)   { this.expert2  = expert2;  }
    public void setExpert3(String expert3)   { this.expert3  = expert3;  }
    public void setExpert4(String expert4)   { this.expert4  = expert4;  }
}