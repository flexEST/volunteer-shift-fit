import java.nio.file.*;
import java.util.*;
import java.io.*;

class ShiftFit {
    record Person(String id,int limit,Set<String> skills,Set<String> rounds){}
    record Slot(String id,String round,String skill){}
    static class Edge {
        int to,rev,cap;
        Edge(int to,int rev,int cap){this.to=to;this.rev=rev;this.cap=cap;}
    }
    static class Graph {
        final List<List<Edge>> g=new ArrayList<>();
        int vertex(){g.add(new ArrayList<>());return g.size()-1;}
        Edge edge(int a,int b,int cap){
            Edge forward=new Edge(b,g.get(b).size(),cap);
            g.get(b).add(new Edge(a,g.get(a).size(),0));
            g.get(a).add(forward);return forward;
        }
        int max(int start,int end){
            int total=0;
            while(true){
                int[] parent=new int[g.size()], position=new int[g.size()];
                Arrays.fill(parent,-1);parent[start]=start;
                var queue=new ArrayDeque<Integer>();queue.add(start);
                while(!queue.isEmpty()&&parent[end]<0){
                    int v=queue.remove();
                    for(int i=0;i<g.get(v).size();i++){
                        Edge e=g.get(v).get(i);
                        if(e.cap>0&&parent[e.to]<0){parent[e.to]=v;position[e.to]=i;queue.add(e.to);}
                    }
                }
                if(parent[end]<0)return total;
                for(int v=end;v!=start;v=parent[v]){
                    Edge e=g.get(parent[v]).get(position[v]);e.cap--;g.get(v).get(e.rev).cap++;
                }
                total++;
            }
        }
    }
    record Link(String person,Edge edge){}
    static void require(boolean b,String why){if(!b)throw new IllegalArgumentException(why);}
    static void id(String s){require(s.matches("[A-Za-z0-9][A-Za-z0-9_.-]{0,63}"),"invalid identifier: "+s);}
    static Set<String> ids(String s){
        Set<String> a=new TreeSet<>();
        if(s.isEmpty())return a;
        for(String w:s.split(",",-1)){id(w);require(a.add(w),"repeated list identifier: "+w);}
        return a;
    }
    static List<String[]> read(String file,String header)throws IOException{
        Path path=Path.of(file);
        require(Files.size(path)<=256000,"file exceeds 256000 bytes: "+file);
        List<String> all=Files.readAllLines(path);
        require(!all.isEmpty()&&all.get(0).equals(header),"unexpected TSV header: "+file);
        require(all.size()<=201,"at most 200 rows per file");
        List<String[]> rows=new ArrayList<>();
        for(int i=1;i<all.size();i++){
            if(all.get(i).isBlank())continue;
            String[] fields=all.get(i).split("\t",-1);
            require(fields.length==header.split("\t",-1).length,"column count at "+file+":"+(i+1));
            rows.add(fields);
        }
        return rows;
    }
    static int run(String[] args)throws IOException{
        require(args.length==2,"usage: java ShiftFit.java VOLUNTEERS.tsv SLOTS.tsv");
        Map<String,Person> people=new TreeMap<>();
        Map<String,Slot> slots=new TreeMap<>();
        Set<String> rounds=new TreeSet<>();
        for(var a:read(args[1],"slot\tround\tskill")){
            id(a[0]);id(a[1]);id(a[2]);rounds.add(a[1]);
            require(slots.putIfAbsent(a[0],new Slot(a[0],a[1],a[2]))==null,"duplicate slot: "+a[0]);
        }
        for(var a:read(args[0],"volunteer\tmax_shifts\tskills\trounds")){
            id(a[0]);require(a[1].matches("[0-9]{1,3}"),"invalid max_shifts: "+a[1]);
            int lim=Integer.parseInt(a[1]);require(lim<=200,"max_shifts exceeds 200");
            var avail=ids(a[3]);require(rounds.containsAll(avail),"unknown round for "+a[0]);
            require(people.putIfAbsent(a[0],new Person(a[0],lim,ids(a[2]),avail))==null,"duplicate volunteer: "+a[0]);
        }
        Graph graph=new Graph();
        int start=graph.vertex(),end=graph.vertex();
        Map<String,Integer> slotVertices=new TreeMap<>();
        Map<String,List<Link>> links=new TreeMap<>();
        for(var s:slots.values()){
            int v=graph.vertex(); slotVertices.put(s.id,v);graph.edge(v,end,1);
            links.put(s.id,new ArrayList<>());
        }
        for(var p:people.values()){
            if(p.limit==0)continue;
            int v=graph.vertex();graph.edge(start,v,p.limit);
            Map<String,Integer> gates=new TreeMap<>();
            for(var s:slots.values())if(p.rounds.contains(s.round)&&p.skills.contains(s.skill)){
                int gate=gates.computeIfAbsent(s.round,r->{int x=graph.vertex();graph.edge(v,x,1);return x;});
                links.get(s.id).add(new Link(p.id,graph.edge(gate,slotVertices.get(s.id),1)));
            }
        }
        int covered=graph.max(start,end);
        System.out.println("slot\tround\tskill\tvolunteer\tstatus");
        for(var s:slots.values()){
            var candidates=links.get(s.id);
            String as=candidates.stream().filter(l->l.edge.cap==0).map(Link::person).findFirst().orElse("");
            String status=!as.isEmpty()?"assigned":candidates.isEmpty()?"no_eligible_volunteer":"capacity_conflict";
            System.out.printf("%s\t%s\t%s\t%s\t%s%n",s.id,s.round,s.skill,as,status);
        }
        System.err.println("coverage: "+covered+"/"+slots.size());
        return covered==slots.size()?0:1;
    }
    public static void main(String[] args){
        try{System.exit(run(args));}
        catch(IOException|IllegalArgumentException e){System.err.println(e.getMessage());System.exit(2);}
    }
}
