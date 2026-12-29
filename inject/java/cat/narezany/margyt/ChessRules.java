package cat.narezany.margyt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

final class ChessRules {
    static final int P=1,N=2,B=3,R=4,Q=5,K=6;
    static final String FILES="abcdefgh", PIECES=" pnbrqk";
    private static final int[] DX={1,-1,0,0,1,-1,1,-1,2,2,-2,-2,1,-1,1,-1};
    private static final int[] DY={0,0,1,-1,1,1,-1,-1,1,-1,1,-1,2,2,-2,-2};
    private static final int[] WORTH={0,100,315,330,500,920,20000};
    private static final int[] BACK={R,N,B,Q,K,B,N,R};
    int[] cells=new int[64];
    int side=1, rights=15, ep=-1, half, last=-1;

    ChessRules() {
        for(int i=0;i<8;i++){
            cells[i]=BACK[i]; cells[i+56]=-BACK[i];
            cells[8+i]=P; cells[48+i]=-P;
        }
    }

    private ChessRules(ChessRules old) {
        System.arraycopy(old.cells,0,cells,0,64);
        side=old.side;rights=old.rights;ep=old.ep;half=old.half;
    }

    static int from(int m){return m&63;}
    static int to(int m){return (m>>6)&63;}
    static int promote(int m){return m>>12;}
    static String square(int i){return ""+FILES.charAt(i%8)+(1+i/8);}
    static String uci(int m){
        return square(from(m))+square(to(m))+(promote(m)==0?"":String.valueOf(PIECES.charAt(promote(m))));
    }

    private static int at(int col,int row){
        return (col|row)<0 || col>7 || row>7 ? -1 : row*8+col;
    }

    private boolean attacked(int s,int enemy){
        for(int d=0;d<16;d++){
            int x=s%8,y=s/8;
            for(int step=1;;step++){
                x+=DX[d]; y+=DY[d];
                int t=at(x,y);
                if(t<0)break;
                int a=cells[t]*enemy;
                if(d>=8){
                    if(a==N)return true;
                    break;
                }
                if(a==0)continue;
                if(a==Q || a==(d<4?R:B))return true;
                if(step==1 && (a==K || (d>=4 && a==P && DY[d]==-enemy)))return true;
                break;
            }
        }
        return false;
    }

    private boolean check(int team){
        for(int i=0;i<64;i++)if(cells[i]==team*K)return attacked(i,-team);
        return true;
    }

    boolean check(){return check(side);}

    private static int corner(int sq){
        return sq==7?1:sq==0?2:sq==63?4:sq==56?8:0;
    }

    ChessRules after(int move){
        ChessRules b=new ChessRules(this);
        int s=from(move), t=to(move), p=cells[s]*side;
        b.last=move;
        b.half=p==P||cells[t]!=0?0:half+1;
        b.ep=p==P&&Math.abs(t-s)==16?(s+t)/2:-1;
        b.rights&=~(corner(s)|corner(t));
        if(p==P&&t==ep)b.cells[t-side*8]=0;
        if(p==K){
            b.rights&=side==1?12:3;
            if(Math.abs(s-t)==2){
                int rook=t>s?s+3:s-4;
                b.cells[rook]=0;
                b.cells[(s+t)/2]=side*R;
            }
        }
        b.cells[s]=0;
        b.cells[t]=side*(promote(move)==0?p:promote(move));
        b.side=-side;
        return b;
    }

    private void add(ArrayList<Integer> out,int s,int t){
        int m=s|(t<<6);
        if(after(m).check(side))return;
        if(cells[s]*side==P && (t<8||t>=56)){
            for(int p=Q;p>=N;p--)out.add(m|(p<<12));
        }else out.add(m);
    }

    ArrayList<Integer> legal(){
        ArrayList<Integer> out=new ArrayList<>(40);
        for(int s=0;s<64;s++){
            int p=cells[s]*side,x=s%8,y=s/8;
            if(p<=0)continue;
            if(p==P){
                int ahead=s+side*8;
                if(cells[ahead]==0){
                    add(out,s,ahead);
                    if(y==(side>0?1:6) && cells[ahead+side*8]==0)add(out,s,ahead+side*8);
                }
                for(int d=-1;d<=1;d+=2){
                    int t=at(x+d,y+side);
                    if(t>=0&&(cells[t]*side<0||t==ep))add(out,s,t);
                }
                continue;
            }
            if(p==K && s==(side>0?4:60) && rights!=0 && !attacked(s,-side)){
                for(int d=-1;d<=1;d+=2){
                    int rook=s+(d>0?3:-4);
                    if((rights&corner(rook))==0||cells[rook]!=side*R)continue;
                    if(cells[s+d]==0 && cells[s+2*d]==0 && (d>0||cells[s-3]==0) && !attacked(s+d,-side))
                        add(out,s,s+2*d);
                }
            }
            for(int d=p==N?8:p==B?4:0;d<(p==N?16:p==R?4:8);d++){
                int a=x,b=y;
                while(true){
                    a+=DX[d];b+=DY[d];
                    int t=at(a,b);
                    if(t<0||cells[t]*side>0)break;
                    add(out,s,t);
                    if(cells[t]!=0||p==K||p==N)break;
                }
            }
        }
        return out;
    }

    ChessRules play(String notation){
        for(int m:legal())if(uci(m).equals(notation))return after(m);
        throw new IllegalArgumentException("Invalid move");
    }

    String key(){
        int allowed=-1;
        if(ep!=-1)for(int m:legal())if(to(m)==ep&&cells[from(m)]==side*P)allowed=ep;
        return java.util.Arrays.toString(cells)+":"+side+":"+rights+":"+allowed;
    }

    boolean insufficient(){
        int knights=0,bishops=0;
        for(int i=0;i<64;i++){
            int p=Math.abs(cells[i]);
            if(p==P||p==Q||p==R)return false;
            if(p==N)knights++;
            if(p==B)bishops|=1<<((i%8+i/8)%2);
        }
        return knights==0?bishops!=3:knights==1&&bishops==0;
    }

    static final class Game {
        ChessRules board=new ChessRules();
        final ArrayList<String> moves=new ArrayList<>();
        private final HashMap<String,Integer> seen=new HashMap<>();
        String end="";
        Game(){seen.put(board.key(),1);}
        void play(String move){
            if(!end.isEmpty())throw new IllegalStateException();
            board=board.play(move);
            moves.add(move);
            String key=board.key();
            int repeats=seen.containsKey(key)?seen.get(key)+1:1;
            seen.put(key,repeats);
            if(board.legal().isEmpty())end=board.check()?(board.side<0?"white":"black"):"stalemate";
            else if(board.insufficient())end="material";
            else if(board.half>=100)end="fifty";
            else if(repeats>=3)end="repeat";
        }
    }

    int material(){
        int total=0;
        for(int p:cells){
            int type=Math.abs(p);
            total+=Integer.signum(p)*(type==P?1:type==N||type==B?3:type==R?5:type==Q?9:0);
        }
        return total;
    }

    private int score(){
        int score=0;
        for(int s=0;s<64;s++){
            int p=Math.abs(cells[s]);
            if(p==0)continue;
            int color=Integer.signum(cells[s]);
            int center=14-Math.abs(2*(s%8)-7)-Math.abs(2*(s/8)-7);
            int advance=color>0?s/8:7-s/8;
            int extra=p==P?advance*7+center:p==N||p==B?center*4:p==K?-center*2:0;
            score+=color*(WORTH[p]+extra);
        }
        return score*side;
    }

    private int rank(int move){
        return 12*WORTH[Math.abs(cells[to(move)])]+WORTH[promote(move)]-WORTH[Math.abs(cells[from(move)])];
    }

    private int search(int depth,int low,int high,int[] budget){
        if(Thread.currentThread().isInterrupted()||--budget[0]<0)return score();
        if(depth==0&&!check())return score();
        ArrayList<Integer> moves=legal();
        if(moves.isEmpty())return check()?-50000-depth:0;
        if(half>=100||insufficient())return 0;
        if(depth<=0)return score()-40;
        java.util.Collections.sort(moves,(a,b)->rank(b)-rank(a));
        int best=-100000;
        for(int move:moves){
            int value=-after(move).search(depth-1,-high,-low,budget);
            if(value>best)best=value;
            low=Math.max(low,best);
            if(low>=high || budget[0]<=0)break;
        }
        return best;
    }

    int choose(int level,Random rng){
        ArrayList<Integer> moves=legal();
        if(moves.isEmpty())return -1;
        if(level==0 || (level==1&&rng.nextInt(100)<40))return moves.get(rng.nextInt(moves.size()));
        java.util.Collections.shuffle(moves,rng);
        java.util.Collections.sort(moves,(a,b)->rank(b)-rank(a));
        int best=-100000,pick=moves.get(0);
        int[] budget={18000};
        for(int m:moves){
            if(Thread.currentThread().isInterrupted())break;
            ChessRules next=after(m);
            int noise=level==1?rng.nextInt(185):rng.nextInt(19);
            int value=-next.search(level==1?0:2,-100000,100000,budget)+noise;
            if(Math.abs(to(m)-from(m))==2&&Math.abs(cells[from(m)])==K)value+=55;
            if(budget[0]<=0)break;
            if(value>best){best=value;pick=m;}
        }
        return pick;
    }
}
