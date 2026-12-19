from pathlib import Path
import matplotlib as mpl
import matplotlib.pyplot as plt
import matplotlib.font_manager as fm
import numpy as np
for path in fm.findSystemFonts():
 if 'NotoSansCJK-Regular' in path:fm.fontManager.addfont(path)
mpl.rcParams.update({'font.family':['DejaVu Sans','Noto Sans CJK JP'],'font.size':13,'axes.spines.top':False,'axes.spines.right':False,'axes.spines.left':False,'axes.spines.bottom':False,'text.color':'#13364b','axes.labelcolor':'#13364b','xtick.color':'#35546a','ytick.color':'#35546a','axes.titleweight':'bold'})
navy,teal,orange='#163751','#087e79','#c45327'
Path('figures').mkdir(exist_ok=True)
def setup(num,title,sub):
 global f,a,b
 f,(a,b)=plt.subplots(1,2,figsize=(15,8.4));f.subplots_adjust(top=.68,bottom=.2,left=.13,right=.95,wspace=.42)
 f.text(.05,.93,'STAIR PULSE     /     '+num,color=teal,weight='bold')
 f.text(.05,.84,title,fontsize=23,weight='bold');f.text(.05,.78,sub,fontsize=16)
def done(name,footer):
 f.text(.05,.06,footer,fontsize=13);f.savefig('figures/'+name+'.png',dpi=110);plt.close()
def bars(ax,labels,v,title,limit,fmt):
 ax.barh(labels,v,color=[teal]+[navy]*(len(v)-1),height=.58);ax.invert_yaxis();ax.set_xlim(0,limit);ax.set_title(title,pad=15);ax.set_xticks([])
 for i,x in enumerate(v):ax.text(x+limit*.02,i,fmt.format(x),va='center',weight='bold')
setup('01','Stair direction across two staircases','兩座樓梯交叉測試  /  12 次完整行程')
bars(a,['Acc + gyro','Acc','Gyro'],[12,12,9],'Correct trials  /  正確次數',15,'{}/12')
x=np.arange(4);b.bar(x-.18,[11,11,13,13],.36,color=navy,label='Actual 實際');b.bar(x+.18,[12,11,14,15],.36,color=teal,label='Detected 偵測');b.set_xticks(x,['A ↑','A ↓','B ↑','B ↓']);b.legend(ncol=2,fontsize=11);b.set_ylim(0,19);b.set_title('Separate step pilot  /  另四次計步測試')
done('stairs','Whole trips, one session  /  單次實驗，行程結束後分類     •     Step MAE 1.00  /  平均絕對誤差 1 步')
setup('02','The light and optical channels responded separately','遮光與白紙反射測試  /  穩定區間中位數')
labels=['Base','Shade','Paper','End']
a.plot(x,[827,914,826,825],'o-',lw=3,color=teal);a.axhline(897.5,ls='--',color=orange,label='Dim 低光 ≥ 897.5');a.set_ylim(800,950);a.legend();a.set_title('LDR counts  /  光敏電阻')
for i,v in enumerate([827,914,826,825]):a.text(i,v+6,str(v),ha='center')
b.bar(x-.17,[11,12,10764,10],.34,color=navy,label='IR 紅外光');b.bar(x+.17,[17,17,3250,18],.34,color=orange,label='Red 紅光');b.set_yscale('log');b.legend();b.set_title('Optical counts • log scale  /  光學值（對數）')
for ax in [a,b]:ax.set_xticks(x,labels)
done('bench','Baseline → LDR covered → paper → recovery  /  基準 → 遮光 → 白紙反射 → 恢復     •     Low light 低光 14.42 s')
setup('03','Live pulse estimates matched Java replay','平板與 Java 回放逐列一致  /  4,703 筆 Arduino 紀錄')
bars(a,['91–93','94–96','97–99','100–102'],[5,8,12,7],'Windows by BPM  /  各脈搏區間視窗數',16,'{}')
b.pie([32,2],colors=[teal,'#e2e9ee'],startangle=90,wedgeprops=dict(width=.19,edgecolor='white'));b.text(0,0,'32 / 34',ha='center',va='center',fontsize=24,weight='bold');b.set_title('Accepted windows  /  通過品質檢查')
done('pulse','Median 中位數 97.5 BPM   •   8 s windows, 1 s stride  /  每秒更新   •   No reference device  /  無參考儀器')
setup('04','Classifying self-reported falls in the past year','過去一年自述跌倒史分類  /  CDC BRFSS 2020  •  65+')
bars(a,['HGB','Random forest','Extra trees','Logistic'],[.69317,.69187,.68976,.68432],'Validation AUROC  /  驗證集',.86,'{:.4f}')
b.imshow([[8183,5602],[1860,3744]],cmap='Blues',vmin=0,vmax=9000)
for i,row in enumerate([[8183,5602],[1860,3744]]):
 for j,z in enumerate(row):b.text(j,i,f'{z:,}',ha='center',va='center',fontsize=22,color='white' if z>5000 else navy)
b.set_xticks([0,1],['No 無','Yes 有']);b.set_yticks([0,1],['No 無','Yes 有']);b.set_xlabel('Predicted 預測');b.set_ylabel('Reported 自述');b.set_title('Test • n = 19,389  /  測試集')
done('model','Test AUROC 0.6845  (95% CI 0.6762–0.6926)   •   Retrospective only  /  僅回顧性分類')
setup('05','Calibration and model interpretation','測試集校準與特徵置換重要性  /  19,389 人')
a.plot([0,.65],[0,.65],'--',color=navy);a.plot([.13416,.15312,.18369,.20754,.23385,.26899,.30948,.35769,.43631,.59118],[.14047,.14046,.18696,.19791,.24247,.26729,.30119,.36875,.46519,.58020],'o-',lw=3,color=teal);a.set(xlabel='Predicted 預測',ylabel='Observed 觀察',title='10 groups  /  十分位校準')
bars(b,['Walking 行走','Physical 身體','Depression 憂鬱','Arthritis 關節炎','Mental 心理'],[.031704,.023738,.013192,.008672,.006547],'AUROC drop  /  AUROC 降幅',.042,'{:.4f}')
done('calibration','ECE 0.00998   •   Brier 0.18616   •   Model reliance does not establish causality  /  特徵重要性不代表因果關係')
