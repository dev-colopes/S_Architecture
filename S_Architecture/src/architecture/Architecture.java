package architecture;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Scanner;


import components.Bus;
import components.Demux;
import components.Memory;
import components.Register;
import components.Ula;

public class Architecture {
	
	private boolean simulation; //this boolean indicates if the execution is done in simulation mode.
								//simulation mode shows the components' status after each instruction
	
	
	private boolean halt;
	private Bus extbus1;
	private Bus intbus1;
	private Bus intbus2;
	private Memory memory;
	private Memory statusMemory;
	private int memorySize;
	private Register PC;
	private Register IR;
	private Register RPG;
	private Register RPG1;
	private Register RPG2;
	private Register RPG3;
	private Register STKTOP;
	private Register STKBOT;
	private Register Flags;
	private Ula ula;
	private Demux demux; //only for multiple register purposes
	
	private ArrayList<String> commandsList;
	private ArrayList<Register> registersList;
	
	

	/**
	 * Instanciates all components in this architecture
	 */
	private void componentsInstances() {
		//don't forget the instantiation order
		//buses -> registers -> ula -> memory
		extbus1 = new Bus();
		intbus1 = new Bus();
		intbus2 = new Bus();
		PC = new Register("PC", extbus1, intbus1);
		IR = new Register("IR", extbus1, intbus1);
		RPG = new Register("RPG0", extbus1, intbus1);
		RPG1 = new Register ("RPG1", extbus1, intbus1);
		RPG2 = new Register("RPG2", extbus1, intbus1);
		RPG3 = new Register("RPG3", extbus1, intbus1);
		STKTOP = new Register("STKTOP", intbus1, intbus1);
		STKBOT = new Register("STKBOT", intbus2, intbus2);
		Flags = new Register(2, intbus2);
		fillRegistersList();
		ula = new Ula(intbus1, intbus2);
		statusMemory = new Memory(2, extbus1);
		memorySize = 128;
		memory = new Memory(memorySize, extbus1);
		intbus1.put(memorySize - 1); // 127 = última posição da memória
		STKTOP.internalStore();      // STKTOP <- 127 (topo inicial da pilha)
		demux = new Demux(); //this bus is used only for multiple register operations
		
		fillCommandsList();
	}

	/**
	 * This method fills the registers list inserting into them all the registers we have.
	 * IMPORTANT!
	 * The first register to be inserted must be the default RPG
	 */
	private void fillRegistersList() {
		registersList = new ArrayList<Register>();
		registersList.add(RPG);
		registersList.add(RPG1);
		registersList.add(RPG2);
		registersList.add(RPG3);
		registersList.add(PC);
		registersList.add(IR);
		registersList.add(Flags);
		registersList.add(STKTOP);
		registersList.add(STKBOT);
	}

	/**
	 * Constructor that instanciates all components according the architecture diagram
	 */
	public Architecture() {
		componentsInstances();
		
		//by default, the execution method is never simulation mode
		simulation = false;
	}

	
	public Architecture(boolean sim) {
		componentsInstances();
		
		//in this constructor we can set the simoualtion mode on or off
		simulation = sim;
	}



	//getters
	
	protected Bus getExtbus1() {
		return extbus1;
	}

	protected Bus getIntbus1() {
		return intbus1;
	}

	protected Bus getIntbus2() {
		return intbus2;
	}

	protected Memory getMemory() {
		return memory;
	}

	protected Register getPC() {
		return PC;
	}

	protected Register getIR() {
		return IR;
	}

	protected Register getRPG() {
		return RPG;
	}
	
	protected Register getSTKTOP() {
		return STKTOP;
	}

	protected Register getFlags() {
		return Flags;
	}

	protected Ula getUla() {
		return ula;
	}

	public ArrayList<String> getCommandsList() {
		return commandsList;
	}



	//all the microprograms must be impemented here
	//the instructions table is
	/*
	 *
			add addr (rpg <- rpg + addr)
			sub addr (rpg <- rpg - addr)
			jmp addr (pc <- addr)
			jz addr  (se bitZero pc <- addr)
			jn addr  (se bitneg pc <- addr)
			read addr (rpg <- addr)
			store addr  (addr <- rpg)
			ldi x    (rpg <- x. x must be an integer)
			inc    (rpg++)
			move regA regB (regA <- regB)
	 */
	
	/**
	 * This method fills the commands list arraylist with all commands used in this architecture
	 */
	protected void fillCommandsList() {
		commandsList = new ArrayList<String>();
		commandsList.add("add");   //0
		commandsList.add("sub");   //1
		commandsList.add("jmp");   //2
		commandsList.add("jz");    //3
		commandsList.add("jn");    //4
		commandsList.add("read");  //5
		commandsList.add("store"); //6
		commandsList.add("ldi");   //7
		commandsList.add("inc");   //8		
		commandsList.add("moveRegReg"); //9
		commandsList.add("addRegReg"); // 10
		commandsList.add("addMemReg"); // 11
		commandsList.add("addRegMem"); // 12
		commandsList.add("subRegReg"); // 13
		commandsList.add("subImmReg"); // 14
		commandsList.add("jmpMem"); // 15
		commandsList.add("jnz"); // 16
		commandsList.add("jeq"); // 17
		commandsList.add("jlw"); // 18
		commandsList.add("incReg"); // 19
		commandsList.add("subMemReg"); // 20
		commandsList.add("moveRegMem"); // 21
		commandsList.add("moveMemReg"); // 22
		commandsList.add("moveImmReg"); // 23
		commandsList.add("call"); // 24
		commandsList.add("ret"); // 25
	}

	
	/**
	 * This method is used after some ULA operations, setting the flags bits according the result.
	 * @param result is the result of the operation
	 * NOT TESTED!!!!!!!
	 */
	private void setStatusFlags(int result) {
		Flags.setBit(0, 0);
		Flags.setBit(1, 0);
		if (result==0) { //bit 0 in flags must be 1 in this case
			Flags.setBit(0,1);
		}
		if (result<0) { //bit 1 in flags must be 1 in this case
			Flags.setBit(1,1);
		}
	}

	/**
	 * This method implements the microprogram for
	 * 					ADD address
	 * In the machine language this command number is 0, and the address is in the position next to him
	 *    
	 * where address is a valid position in this memory architecture
	 * The method reads the value from memory (position address) and 
	 * performs an add with this value and that one stored in the RPG (the first register in the register list).
	 * The final result must be in RPG (the first register in the register list).
	 * @param address
	 */
	public void add() {
		PC.internalRead(); //pc -> intbus1 (lado interno do PC)
		ula.store(1);      //ULA(1) <- intbus1  [store() le o intbus1]
		ula.inc();
		ula.read(1);       //intbus1 <- ULA(1)  [read() escreve no intbus1]
		PC.internalStore(); //now PC points to the parameter address
		
		RPG.internalRead(); //rpg -> intbus1
		ula.store(0);       //ULA(0) = 1o operando (o valor atual do RPG)
		PC.read();          //pc -> extbus1 (memory so enxerga o extbus1)
		memory.read(); // the parameter is now in the external bus. 
						//but the parameter is an address and we need the value
		memory.read(); //now the value is in the external bus
		RPG.store();        //rpg <- extbus1 (guarda o valor da memoria; ULA(0) ja tem o 1o operando)
		RPG.internalRead(); //rpg -> intbus1
		ula.store(1);       //ULA(1) = 2o operando (valor lido da memoria)
		ula.add();          //ULA(1) = ULA(0) + ULA(1)
		ula.read(1);        //resultado -> intbus1
		setStatusFlags(intbus1.get()); //changing flags due the end of the operation
		RPG.internalStore(); //rpg <- intbus1 - now the add is complete
		
		PC.internalRead(); //we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the next instruction. We go back to the FETCH status.
	}

	/*
	 * This method implements the microprogram for
	 * 			add % <regA> % <regB> | regB <- regA + regB
	 * 
	 */
	public void addRegReg() {
		// primeiro parametro: regA id
		PC.internalRead(); //pc -> intbus1
		ula.store(1);      //ula <- intbus1
		ula.inc();
		ula.read(1);       //ula -> intbus1
		PC.internalStore(); //agora o pc aponta para o primeiro parametro
		
		PC.read();         //pc -> extbus (memoria apenas enxerga o barramento externo)
		memory.read();     //o regA id está agora no barramento externo
		demux.setValue(extbus1.get()); //seleciona regA
		registersInternalRead();       //regA value -> intbus1
		ula.store(0);      //primeiro operando está em ULA(0)
		
		// segundo parametro: regB id
		ula.inc();
		ula.read(1);
		PC.internalStore(); //agora o pc aponta para o segundo parametro
		
		PC.read();
		memory.read();     //o regB id esta agora no barramento externo
		demux.setValue(extbus1.get()); //seleciona o regB
		registersInternalRead();       //regB value -> intbus1
		ula.store(1);      //segundo operaando na ULA(1)
		
		//--- a operação
		ula.add();         //ULA(1) = ULA(0) + ULA(1)
		ula.read(1);       //o resultado em intbus1
		setStatusFlags(intbus1.get()); //troca as flags devido ao termino da operacao
		registersInternalStore();      //demux continua selecionado regB, so regB <- intbus1
		
		//--- PC++ entao nos voltamos para o FETCH status
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //agora o pc aponta para a proxima instrução
	}
	
	/*
	 * This method implements the microprogram for
	 * 			add <mem> % <regA> | RegA <- memória[mem] + RegA
	 * 
	 * DOIS parâmetros: endereço em mem[PC+1] e id do regA em mem[PC+2],
	 * logo o PC avança 3 posições. O RPG é usado apenas como PONTE
	 * temporária do valor vindo da memória (RPG.store()), por isso o regA
	 * deve ser outro registrador (ex.: RPG1) para não perder o operando.
	 * */
	
	public void addMemReg() {
		// PC++ -> pc aponta para o parâmetro <mem> (posição 11)
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
		// pegando o dado da memória e jogando na ULA(0)
		PC.read();
		memory.read();   // barramento externo = endereço (40)
		memory.read();   // barramento externo = dado (5)
		RPG.store();     // RPG <- dado (ponte temporária)
		RPG.internalRead();
		ula.store(0);    // ULA(0) = memória[mem]
		
		// PC++ -> pc aponta para o parâmetro <regA> (posição 12)
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		PC.read();
		memory.read();   // barramento externo = id do regA (1)
		demux.setValue(extbus1.get()); // seleciona o regA
		registersInternalRead();       // regA -> intbus1
		ula.store(1);    // ULA(1) = RegA
		
		// a operação: RegA <- memória[mem] + RegA
		ula.add();       // ULA(1) = ULA(0) + ULA(1)
		ula.read(1);
		setStatusFlags(intbus1.get());
		registersInternalStore();      // RegA <- resultado
		
		// PC++ -> próxima instrução (posição 13)
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
	}
	
	/*
	 * this method implements the microprogram for
	 * 		add %<regA> <mem> | Memória[mem] <- RegA + memória[mem]
	 * 
	 * DOIS parâmetros: id do regA (PC+1) e endereço (PC+2); o PC avança 3
	 * posições. O RPG é a ponte do valor da memória e também recebe o
	 * resultado (que é gravado na memória em seguida por RPG.read()).
	 * */
	public void addRegMem() {
		// PC++ -> pc aponta para o parâmetro <regA> (posição 11)
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
		PC.read();         //pc -> extbus (memoria apenas enxerga o barramento externo)
		memory.read();     //o regA id está agora no barramento externo
		demux.setValue(extbus1.get()); //seleciona regA
		registersInternalRead();       //regA value -> intbus1
		ula.store(0);      //primeiro operando está em ULA(0)
		
		// PC++ -> pc aponta para o parâmetro <mem> (posição 12)
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		// pegando o dado da memoria (ponte: RPG) e jogando na ULA(1)
		PC.read();
		memory.read();     // extbus1 = endereço (40)
		memory.read();     // extbus1 = dado (5)
		RPG.store();       // RPG <- 5 (ponte temporária)
		RPG.internalRead();
		ula.store(1);      // ULA(1) = memória[mem]
		
		// a operação: RegA + memória[mem]
		ula.add();
		ula.read(1);
		setStatusFlags(intbus1.get());
		RPG.internalStore();
		
		// mem[40] <- 13 (mesmo padrão do comando store())
		PC.read();                    // extbus1 = 12
		memory.read();                // extbus1 = 40 (endereço do parâmetro)
		memory.store();               // memory guarda a posição 40
		RPG.read();              // extbus1 = 13 (valor do RPG2)
		memory.store();               // mem[40] = 13
		
		// PC++ -> próxima instrução (posição 13)
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
	}

	/**
	 * This method implements the microprogram for
	 * 					SUB address
	 * In the machine language this command number is 1, and the address is in the position next to him
	 *    
	 * where address is a valid position in this memory architecture
	 * The method reads the value from memory (position address) and 
	 * performs an SUB with this value and that one stored in the rpg (the first register in the register list).
	 * The final result must be in RPG (the first register in the register list).
	 * @param address
	 */
	public void sub() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the parameter address
		
		RPG.internalRead();
		ula.store(0); //the rpg value is in ULA (0). This is the first parameter
		PC.read(); 
		memory.read(); // the parameter is now in the external bus. 
						//but the parameter is an address and we need the value
		memory.read(); //now the value is in the external bus
		RPG.store();
		RPG.internalRead();
		ula.store(1); //the rpg value is in ULA (1). This is the second parameter
		ula.sub(); //the result is in the second ula's internal register
		ula.read(1); //the operation result is in the internalbus 1
		setStatusFlags(intbus1.get()); //changing flags due the end of the operation
		RPG.internalStore(); //now the sub is complete
		
		PC.internalRead(); //we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the next instruction. We go back to the FETCH status.
	}
	
	/*
	 * This method implements the microprogram for 
	 * 	sub <regA> <regB>      || RegB <- RegA - RegB	
	 * 	
	 * */
	public void subRegReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the parameter address
		
		PC.read();         //pc -> extbus (memoria apenas enxerga o barramento externo)
		memory.read();     //o regA id está agora no barramento externo
		demux.setValue(extbus1.get()); //seleciona regA
		registersInternalRead();       //regA value -> intbus1
		ula.store(0);      //primeiro operando está em ULA(0)
		
		ula.inc();
		ula.read(1);
		PC.internalStore(); //agora o pc aponta para o segundo parametro
		
		PC.read();
		memory.read();     //o regB id esta agora no barramento externo
		demux.setValue(extbus1.get()); //seleciona o regB
		registersInternalRead();       //regB value -> intbus1
		ula.store(1);      //segundo operaando na ULA(1)
		
		ula.sub();         //ULA(1) = ULA(0) - ULA(1)
		ula.read(1);       //o resultado em intbus1
		setStatusFlags(intbus1.get()); //troca as flags devido ao termino da operacao
		registersInternalStore();      //demux continua selecionado regB, so regB <- intbus1
		
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //agora o pc aponta para a proxima instrução
	}
	
	/*
	 * 	This method implements the microprogram for 
	 * 		sub <mem> %<regA>      || RegA <- memória[mem] - RegA	
	 * 
	 */
	public void subMemReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
		PC.read();
		memory.read();   // barramento externo = endereço (40)
		memory.read();   // barramento externo = dado (5)
		RPG.store();     // RPG <- dado (ponte temporária)
		RPG.internalRead();
		ula.store(0);    // ULA(0) = memória[mem]
		
		// PC++ -> pc aponta para o parâmetro <regA> (posição 12)
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		PC.read();
		memory.read();   // barramento externo = id do regA (1)
		demux.setValue(extbus1.get()); // seleciona o regA
		registersInternalRead();       // regA -> intbus1
		ula.store(1);    // ULA(1) = RegA
	
		ula.sub();       // ULA(1) = ULA(0) - ULA(1)
		ula.read(1);
		setStatusFlags(intbus1.get());
		registersInternalStore();      // RegA <- resultado
		
		// PC++ -> próxima instrução 
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
}
	
	/*
	 * 	This method implements the microprogram for 
	 * 		sub imm %<regA>        || RegA <- imm - RegA	
	 * 		em tese ao dar memory ready neste caso eu ja pego o valor direto
	 * 
	 */
	public void subImmReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
		PC.read();
		memory.read();   
		RPG.store();     // RPG <- dado (ponte temporária)
		RPG.internalRead();
		ula.store(0);    // ULA(0) = imediato
		
		// PC++ -> pc aponta para o parâmetro <regA> (posição 12)
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		PC.read();
		memory.read();   // barramento externo = id do regA (1)
		demux.setValue(extbus1.get()); // seleciona o regA
		registersInternalRead();       // regA -> intbus1
		ula.store(1);    // ULA(1) = RegA
	
		ula.sub();       // ULA(1) = ULA(0) - ULA(1)
		ula.read(1);
		setStatusFlags(intbus1.get());
		registersInternalStore();      // RegA <- resultado
		
		// PC++ -> próxima instrução 
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
}
	
	/**
	 * This method implements the microprogram for
	 * 					JMP address
	 * In the machine language this command number is 2, and the address is in the position next to him
	 *    
	 * where address is a valid position in this memory architecture (where the PC is redirecto to)
	 * The method reads the value from memory (position address) and 
	 * inserts it into the PC register.
	 * So, the program is deviated
	 * @param address
	 */
	public void jmp() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the parameter address
		PC.read();
		memory.read();
		PC.store();
	}
	
	/**
	 * This method implements the microprogram for
	 * 					JZ address
	 * In the machine language this command number is 3, and the address is in the position next to him
	 *    
	 * where address is a valid position in this memory architecture (where 
	 * the PC is redirected to, but only in the case the ZERO bit in Flags is 1)
	 * The method reads the value from memory (position address) and 
	 * inserts it into the PC register if the ZERO bit in Flags register is setted.
	 * So, the program is deviated conditionally
	 * @param address
	 */
	public void jz() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();//now PC points to the parameter address
		PC.read();
		memory.read();// now the parameter value (address of the jz) is in the external bus
		statusMemory.storeIn1(); //the address is in position 1 of the status memory
		ula.inc();
		ula.read(1);
		PC.internalStore();//now PC points to the next instruction
		PC.read();//now the bus has the next istruction address
		statusMemory.storeIn0(); //the address is in the position 0 of the status memory
		extbus1.put(Flags.getBit(0)); //the ZERO bit is in the external bus 
		statusMemory.read(); //gets the correct address (next instruction or parameter address)
		PC.store(); //stores into PC
	}
	
	/**
	 * This method implements the microprogram for
	 * 					jn address
	 * In the machine language this command number is 4, and the address is in the position next to him
	 *    
	 * where address is a valid position in this memory architecture (where 
	 * the PC is redirected to, but only in the case the NEGATIVE bit in Flags is 1)
	 * The method reads the value from memory (position address) and 
	 * inserts it into the PC register if the NEG bit in Flags register is setted.
	 * So, the program is deviated conditionally
	 * @param address
	 */
	public void jn() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();//now PC points to the parameter address
		PC.read();
		memory.read();// now the parameter value (address of the jz) is in the external bus
		statusMemory.storeIn1(); //the address is in position 1 of the status memory
		ula.inc();
		ula.read(1);
		PC.internalStore();//now PC points to the next instruction
		PC.read();//now the bus has the next istruction address
		statusMemory.storeIn0(); //the address is in the position 0 of the status memory
		extbus1.put(Flags.getBit(1)); //the ZERO bit is in the external bus 
		statusMemory.read(); //gets the correct address (next instruction or parameter address)
		PC.store(); //stores into PC
	}
	
	/*
	 * This method implements the microprogram for
	 * 			jmp <mem>              || PC <- mem (desvio incondicional)
	 */
	
	public void jmpMem() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		PC.read();
		memory.read();
		PC.store();
	}
	
	/*
	 * 	This method implements the microprogram for
	 *		 jnz <mem>               || se última operação≠0 então PC <- mem (desvio condicional)
	 * 
	 */
	public void jnz() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();//now PC points to the parameter address
		PC.read();
		memory.read();// now the parameter value (address of the jnz) is in the external bus
		statusMemory.storeIn0(); // o alvo do desvio vai para a posição 0
		ula.inc();
		ula.read(1);
		PC.internalStore();//now PC points to the next instruction
		PC.read();//now the bus has the next istruction address
		statusMemory.storeIn1(); // a próxima instrução vai para a posição 1
		extbus1.put(Flags.getBit(0)); //the ZERO bit is in the external bus 
		statusMemory.read(); //gets the correct address (next instruction or parameter address)
		PC.store(); //stores into PC
	}
	
	/*
	 * This method implements the microprogram for
	 * 		jeq %<regA> %<regB> <mem>   || se RegA==RegB então PC <- mem (desvio condicional)
	 * */
	public void jeq() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		// pegando o conteudo do regA
		PC.read();
		memory.read();
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(0);
		
		// apontando para o próximo parâmetro
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		// pegando o valor do regB
		PC.read();
		memory.read();
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(1);
		
		ula.sub();
		ula.read(1);              
		setStatusFlags(intbus1.get());
		
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();       
		
		PC.read();
		memory.read();            // extbus1 = alvo do desvio
		statusMemory.storeIn1();  // statusMemory[1] = alvo
		
		ula.inc();
		ula.read(1);              
		PC.internalStore();       
		PC.read();                
		statusMemory.storeIn0();  
		
		extbus1.put(Flags.getBit(0));
		statusMemory.read();
		PC.store();
	}
	
	/*
	 * This method implements the microprogram for
	 * 	jlw %<regA> %<regB> <mem>   || se RegA<RegB então PC <- mem (desvio condicional)
	 */
	public void jlw() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		// pegando o conteudo do regA
		PC.read();
		memory.read();
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(0);
		
		// apontando para o próximo parâmetro
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		// pegando o valor do regB
		PC.read();
		memory.read();
		demux.setValue(extbus1.get());
		registersInternalRead();
		ula.store(1);
		
		ula.sub(); 
		ula.read(1);              
		setStatusFlags(intbus1.get());
		
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();       
		
		PC.read();
		memory.read();            
		statusMemory.storeIn1(); 
		
		ula.inc();
		ula.read(1);
		PC.internalStore();       
		PC.read();                
		statusMemory.storeIn0();  
		
		extbus1.put(Flags.getBit(1));
		statusMemory.read();
		PC.store();
	}
	
	/**
	 * This method implements the microprogram for
	 * 					read address
	 * In the machine language this command number is 5, and the address is in the position next to him
	 *    
	 * where address is a valid position in this memory architecture 
	 * The method reads the value from memory (position address) and 
	 * inserts it into the RPG register (the first register in the register list)
	 * @param address
	 */
	public void read() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the parameter address
		PC.read(); 
		memory.read(); // the address is now in the external bus.
		memory.read(); // the data is now in the external bus.
		RPG.store();
		PC.internalRead(); //we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the next instruction. We go back to the FETCH status.
	}
	
	/**
	 * This method implements the microprogram for
	 * 					store address
	 * In the machine language this command number is 6, and the address is in the position next to him
	 *    
	 * where address is a valid position in this memory architecture 
	 * The method reads the value from RPG (the first register in the register list) and 
	 * inserts it into the memory (position address) 
	 * @param address
	 */
	public void store() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the parameter address
		PC.read(); 
		memory.read();   //the parameter address (pointing to the addres where data must be stored
		                 //is now in externalbus1
		memory.store(); //the address is in the memory. Now we must to send the data
		RPG.read();
		memory.store(); //the data is now stored
		PC.internalRead(); //we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the next instruction. We go back to the FETCH status.
	}
	
	/**
	 * This method implements the microprogram for
	 * 					ldi immediate
	 * In the machine language this command number is 7, and the immediate value
	 *        is in the position next to him
	 *    
	 * The method moves the value (parameter) into the internalbus1 and the RPG 
	 * (the first register in the register list) consumes it 
	 * @param address
	 */
	public void ldi() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the parameter address
		PC.read(); 
		memory.read(); // the immediate is now in the external bus.
		RPG.store();   //RPG receives the immediate
		PC.internalRead(); //we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the next instruction. We go back to the FETCH status.
	}
	
	/**
	 * This method implements the microprogram for
	 * 					inc 
	 * In the machine language this command number is 8
	 *    
	 * The method moves the value in rpg (the first register in the register list)
	 *  into the ula and performs an inc method
	 * 		-> inc works just like add rpg (the first register in the register list)
	 *         with the mumber 1 stored into the memory
	 * 		-> however, inc consumes lower amount of cycles  
	 * 
	 * @param address
	 */
	public void inc() {
		RPG.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		setStatusFlags(intbus1.get());
		RPG.internalStore();
		PC.internalRead(); //we need to make PC points to the next instruction address
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); //now PC points to the next instruction. We go back to the FETCH status.
	}
	
	/*
	 * This method implements the microprogram for
	 * 	inc %<regA>            || RegA ++ 
	 */
	
	public void incReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		PC.read();
		memory.read();
		demux.setValue(extbus1.get());
		
		registersInternalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		setStatusFlags(intbus1.get());
		
		registersInternalStore();
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
	}
	
	/**
	 * This method implements the microprogram for
	 * 					move <reg1> <reg2> 
	 * In the machine language this command number is 9
	 *    
	 * The method reads the two register ids (<reg1> and <reg2>) from the memory, in positions just after the command, and
	 * copies the value from the <reg1> register to the <reg2> register
	 * 
	 */
	
	public void moveRegReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		PC.read(); 
		memory.read();
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		demux.setValue(extbus1.get());
		registersInternalRead(); 
		PC.read();
		memory.read();
		demux.setValue(extbus1.get());
		registersInternalStore(); 
		PC.internalRead(); 
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
	}
	
	/*
	 * This method implements the microprogram for
	 * 		move <mem> %<regA>     || RegA <- memória[mem]
	 * 
	 * DOIS parâmetros: endereço (PC+1) e id do regA (PC+2); PC avança 3 posições.
	 * */
	public void moveRegMem() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
		// parâmetro 1: endereço -> dado (ponte: RPG)
		PC.read();
		memory.read(); // extbus1 = endereço (40)
		memory.read(); // extbus1 = dado (5)
		RPG.store();   // RPG <- dado (ponte temporária)
		
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		PC.read();
		memory.read(); 
		demux.setValue(extbus1.get()); 
		RPG.internalRead();      
		registersInternalStore(); 
		
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
	}
	
	/*
	 * This method implements the microproram for 
	 * 		move %<regA> <mem>     || memória[mem] <- RegA
	 * 
	 * DOIS parâmetros: id do regA (PC+1) e endereço (PC+2); PC avança 3 posições.
	 * */
	public void moveMemReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
		// parâmetro 1: id do regA
		PC.read();
		memory.read(); // extbus1 = id do regA
		demux.setValue(extbus1.get()); // seleciona regA
		
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
		// parâmetro 2: endereço -> mem[40] <- RegA
		PC.read();
		memory.read();
		memory.store(); 
		registersRead(); 
		memory.store();  
		
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
	}
	
	/*
	 * This method implements the microprogram for 
	 * 		move imm %<regA>       || RegA <- immediate
	 * 
	 * DOIS parâmetros: valor imediato (PC+1) e id do regA (PC+2); PC avança 3 posições.
	 * */
	public void moveImmReg() {
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
		PC.read();
		memory.read(); // extbus1 = imediato (42)
		RPG.store();   // RPG <- imediato (ponte temporária)
		
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
		
		// parâmetro 2: id do regA -> RegA <- imediato
		PC.read();
		memory.read(); // extbus1 = id do regA
		demux.setValue(extbus1.get()); // seleciona regA
		RPG.internalRead();       // intbus1 <- imediato
		registersInternalStore(); // RegA <- intbus1
		
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore(); 
	}
	
	/*
	 * 		call <mem>            || PC <- mem ((desvio incondicional) mas, antes de desviar,empilha o
	 *  							 endereço de retorno 
	 * 								 (endereço da instrução imediatamente posterior ao call (push(PC++) )
	 * */
	public void call() {
		// 1) PC++: PC aponta para o parâmetro do call
		PC.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		PC.internalStore();
		
		// 2) guarda o alvo do desvio no RPG (temporário)
		PC.read();
		memory.read();
		RPG.store();
		
		// 3) diz onde empilhar: posição do topo da pilha
		STKTOP.internalRead();
		PC.internalStore();
		PC.read();
		memory.store();
		
		// 4) escreve o endereço de retorno (PC++) na pilha
		ula.inc();
		ula.read(1);
		PC.internalStore();
		PC.read();
		memory.store();
		
		// 5) decrementa o STKTOP: S-S=0, inc->1, sub->S-1
		STKTOP.internalRead();
		ula.store(0);
		STKTOP.internalRead();
		ula.store(1);
		ula.sub();
		ula.inc();
		ula.sub();
		ula.read(1);
		STKTOP.internalStore();
		
		// 6) desvio: PC <- alvo
		RPG.read();
		PC.store();
	}
	
	/*
	 * ret                            || PC <- pop() (desvio incondicional) 
	 * 
	 * */
	
	public void ret() {
		STKTOP.internalRead();
		ula.store(1);
		ula.inc();
		ula.read(1);
		STKTOP.internalStore();
		
		STKTOP.internalRead();
		PC.internalStore();
		PC.read();
		
		memory.read();
		PC.store();
	}
	
	public ArrayList<Register> getRegistersList() {
		return registersList;
	}

	/**
	 * This method performs an (external) read from a register into the register list.
	 * The register id must be in the demux bus
	 */
	private void registersRead() {
		registersList.get(demux.getValue()).read();
	}
	
	/**
	 * This method performs an (internal) read from a register into the register list.
	 * The register id must be in the demux bus
	 */
	private void registersInternalRead() {
		registersList.get(demux.getValue()).internalRead();
	}
	
	/**
	 * This method performs an (external) store toa register into the register list.
	 * The register id must be in the demux bus
	 */
	private void registersStore() {
		registersList.get(demux.getValue()).store();
	}
	
	/**
	 * This method performs an (internal) store toa register into the register list.
	 * The register id must be in the demux bus
	 */
	private void registersInternalStore() {
		registersList.get(demux.getValue()).internalStore();
	}



	/**
	 * This method reads an entire file in machine code and
	 * stores it into the memory
	 * NOT TESTED
	 * @param filename
	 * @throws IOException 
	 */
	public void readExec(String filename) throws IOException {
		   BufferedReader br = new BufferedReader(new		 
		   FileReader(filename+".dxf"));
		   String linha;
		   int i=0;
		   while ((linha = br.readLine()) != null) {
			     extbus1.put(i);
			     memory.store();
			   	 extbus1.put(Integer.parseInt(linha));
			     memory.store();
			     i++;
			}
			br.close();
	}
	
	/**
	 * This method executes a program that is stored in the memory
	 */
	public void controlUnitEexec() {
		halt = false;
		while (!halt) {
			fetch();
			decodeExecute();
		}

	}
	

	/**
	 * This method implements The decode proccess,
	 * that is to find the correct operation do be executed
	 * according the command.
	 * And the execute proccess, that is the execution itself of the command
	 */
	private void decodeExecute() {
		IR.internalRead();
		int command = intbus1.get();
		simulationDecodeExecuteBefore(command);
		switch (command) {
		case 0:
			add();
			break;
		case 1:
			sub();
			break;
		case 2:
			jmp();
			break;
		case 3:
			jz();
			break;
		case 4:
			jn();
			break;
		case 5:
			read();
			break;
		case 6:
			store();
			break;
		case 7:
			ldi();
			break;
		case 8:
			inc();
			break;
		case 9:
			moveRegReg();
			break;
		case 10:
			addRegReg();
			break;
		case 11:
			addMemReg();
			break;
		case 12:
			addRegMem();
			break;
		case 13:
			subRegReg();
			break;
		case 14:
			subImmReg();
			break;
		case 15:
			jmpMem();
			break;
		case 16:
			jnz();
			break;
		case 17:
			jeq();
			break;
		case 18:
			jlw();
			break;
		case 19:
			incReg();
			break;
		case 20:
			subMemReg();
			break;
		case 21:
			moveRegMem();
			break;
		case 22:
			moveMemReg();
			break;
		case 23:
			moveImmReg();
			break;
		case 24: 
			call();
			break;
		case 25:
			ret();
			break;
		default:
			halt = true;
			break;
		}
		if (!simulation)
			simulationDecodeExecuteAfter();
	}

	/**
	 * This method is used to show the components status in simulation conditions
	 * NOT TESTED
	 * @param command 
	 */
	private void simulationDecodeExecuteBefore(int command) {
		System.out.println("----------BEFORE Decode and Execute phases--------------");
		String instruction;
		int parameter = 0;
		for (Register r:registersList) {
			System.out.println(r.getRegisterName()+": "+r.getData());
		}
		if (command !=-1)
			instruction = commandsList.get(command);
		else
			instruction = "END";
		if (hasOperands(instruction)) {
			parameter = memory.getDataList()[PC.getData()+1];
			System.out.println("Instruction: "+instruction+" "+parameter);
		}
		else
			System.out.println("Instruction: "+instruction);
		if ("read".equals(instruction))
			System.out.println("memory["+parameter+"]="+memory.getDataList()[parameter]);
		
	}

	/**
	 * This method is used to show the components status in simulation conditions
	 * NOT TESTED 
	 */
	private void simulationDecodeExecuteAfter() {
		String instruction;
		System.out.println("-----------AFTER Decode and Execute phases--------------");
		System.out.println("Internal Bus 1: "+intbus1.get());
		System.out.println("Internal Bus 2: "+intbus2.get());
		System.out.println("External Bus 1: "+extbus1.get());
		for (Register r:registersList) {
			System.out.println(r.getRegisterName()+": "+r.getData());
		}
		Scanner entrada = new Scanner(System.in);
		System.out.println("Press <Enter>");
		String mensagem = entrada.nextLine();
	}

	/**
	 * This method uses PC to find, in the memory,
	 * the command code that must be executed.
	 * This command must be stored in IR
	 * NOT TESTED!
	 */
	private void fetch() {
		PC.read();
		memory.read();
		IR.store();
		simulationFetch();
	}

	/**
	 * This method is used to show the components status in simulation conditions
	 * NOT TESTED!!!!!!!!!
	 */
	private void simulationFetch() {
		if (simulation) {
			System.out.println("-------Fetch Phase------");
			System.out.println("PC: "+PC.getData());
			System.out.println("IR: "+IR.getData());
		}
	}

	/**
	 * This method is used to show in a correct way the operands (if there is any) of instruction,
	 * when in simulation mode
	 * NOT TESTED!!!!!
	 * @param instruction 
	 * @return
	 */
	private boolean hasOperands(String instruction) {
		if ("inc".equals(instruction) || "ret".equals(instruction))
			return false;
		else
			return true;
	}

	/**
	 * This method returns the amount of positions allowed in the memory
	 * of this architecture
	 * NOT TESTED!!!!!!!
	 * @return
	 */
	public int getMemorySize() {
		return memorySize;
	}
	
	public static void main(String[] args) throws IOException {
		Architecture arch = new Architecture(true);
		arch.readExec("fibonnaci");
		arch.controlUnitEexec();
	}
	

}
