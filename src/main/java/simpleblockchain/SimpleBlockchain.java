package simpleblockchain;

import java.util.ArrayList;

public class SimpleBlockchain {
    public static void main(String[] args) {
        var chain = new ArrayList<Block>();
        String previous = "0";
        for (String data : new String[]{"Начало", "Запись 1", "Запись 2"}) {
            Block b = Block.mine(previous, data, 4);
            chain.add(b);
            previous = b.hash();
            System.out.println(data + "  " + b.hash());
        }
        System.out.println("Цепочка верна: " + (Block.firstInvalid(chain) < 0));
    }
}
