package robusta;

import java.io.*;
import java.util.Iterator;
import java.util.NoSuchElementException;

public class Scanner implements Iterator<Token> {

    private BufferedReader input;   // buffered reader to read file
    private boolean closed; // flag for whether reader is closed or not

    private int lineNum;    // current line number
    private int charPos;    // character offset on current line

    private String scan;    // current lexeme being scanned in
    private int nextChar;   // contains the next char (-1 == EOF)

    // reader will be a FileReader over the source file
    public Scanner (String sourceFileName, Reader reader) {
        // System.out.println("Input: "+sourceFileName);
        input = new BufferedReader(reader);
    
        closed = false;
        lineNum = 1;
        charPos = 1;

        try {
            nextChar = input.read();
        } catch(IOException e) {
            e.printStackTrace();
        }
    }

    // signal an error message
    public void Error (String msg, Exception e) {
        System.err.println("Scanner: Line - " + lineNum + ", Char - " + charPos);
        if (e != null) {
            e.printStackTrace();
        }
        System.err.println(msg);
    }

    /*
     * helper function for reading a single char from input
     * can be used to catch and handle any IOExceptions,
     * advance the charPos or lineNum, etc.
     */
    private int readChar () {
        int c = nextChar;
        //nextChar not EOF -> load new nextChar
        if (c != -1) {
            try {
                nextChar = input.read();
            } catch (IOException e) {
                e.printStackTrace();
            }
            charPos++;
            if (c == '\n') {
                charPos = 1;
                lineNum++;
            }
        }
        return c;
    }

    /*
     * function to query whether or not more characters can be read
     * depends on closed and nextChar
     */
    @Override
    public boolean hasNext () {
        if (nextChar == -1 && closed) {
            return false;
        }
        return true;
    }

    /*
     *	returns next Token from input
     *
     *  invariants:
     *  1. call assumes that nextChar is already holding an unread character
     *  2. return leaves nextChar containing an untokenized character
     *  3. closes reader when emitting EOF
     */
    @Override
    public Token next () {
        if (!hasNext()) {
            throw new NoSuchElementException();
        }

        // Clear whitespace
        clearWhitespace();

        // Get start line and position
        int startLine = lineNum;
        int startPos = charPos;
       
        // Check eof
        if (nextChar == -1) {
            closed = true;
            return Token.EOF(startLine, startPos);
        }

        // Read the current character
        char c = (char)nextChar;

        // Unique one char tokens
        switch (c) {
            case '(', ')', '{', '}', '[', ']', ',', ':', ';', '.':
                readChar();
                return new Token(String.valueOf(c), startLine, startPos);
            default:
                break;
        }

        // DFA for the scanner
        int state = 0;
        scan = "";
        while (true) {
            boolean clearScan = false;
            switch (state) {
                // Start state
                case 0:
                    // arithmetic operators
                    if (c == '+') state = 2;
                    else if (c == '-') state = 3;
                    else if (c == '*' || c == '^' || c == '%') state = 4;
                    else if (c == '/') state = 10;

                    // relational operators
                    else if (c == '=' || c == '<' || c == '>') state = 4;
                    else if (c == '!') state = 5;

                    //  numbers
                    else if (Character.isDigit(c)) state = 6;

                    // words
                    else if (Character.isLetter(c) || c == '_') state = 9;

                    // may encounter whitespace after comments are cleared
                    else if (Character.isWhitespace(nextChar) || c == '\n') {
                        state = 0;
                        clearScan = true;
                    }

                    // no match found, enter error state
                    else state = -1;
                    
                    break;

                // error state
                case -1:
                    return Token.ERROR(scan, startLine, startPos);

                // always accepts
                case 1:
                    return new Token(scan, startLine, startPos);

                // first +
                case 2:
                    if (c == '=' || c == '+') state = 1;
                    else return new Token(scan, startLine, startPos);
                    break;
                // first -
                case 3:
                    if (c == '=' || c == '-') state = 1;
                    else if (Character.isDigit(c)) state = 6;
                    else return new Token(scan, startLine, startPos);
                    break;
                // first *, ^, %, =, <, >
                case 4:
                    if (c == '=') state = 1;
                    else return new Token(scan, startLine, startPos);
                    break;

                // first ! (accept !=, but not ![a-zA-z_0-9])
                case 5:
                    if (c == '=') state = 1;
                    else return Token.ERROR(scan, startLine, startPos);
                    break;

                // digits on left of . for int
                case 6:
                    if (Character.isDigit(c)) state = 6;
                    else if (c == '.') state = 7;
                    else return Token.INT_VAL(scan, startLine, startPos);
                    break;
                // . for float
                case 7:
                    if (Character.isDigit(c)) state = 8;
                    else return Token.ERROR(scan, startLine, startPos);
                    break;
                // digits on right of . for float
                case 8:
                    if (Character.isDigit(c)) state = 8;
                    else return Token.FLOAT_VAL(scan, startLine, startPos);
                    break;

                // letters, digits, and underscores for identifiers and reserved words
                // Let token find reserved words
                case 9:
                    if (Character.isLetter(c) || c == '_' || Character.isDigit(c)) state = 9;
                    else return new Token(scan, startLine, startPos);
                    break;

                // first '/' may be comment or division
                case 10:
                    if (c == '=') state = 1;
                    else if (c == '/') state = 11;
                    else if (c == '*') state = 12;
                    else return new Token(scan, startLine, startPos);
                    break;

                // line comment
                case 11:
                    if (c == '\n') {
                        state = 0;
                        clearScan = true;
                    }
                    else if (nextChar == -1) {
                        closed = true;
                        return Token.EOF(startLine, startPos);
                    }
                    break;

                // enter block comment
                case 12:
                    if (c == '*') state = 13;
                    else if (nextChar == -1) return Token.ERROR(scan, startLine, startPos);
                    break;

                // exit block comment
                case 13:
                    if (c == '/') {
                        state = 0;
                        clearScan = true;
                    }
                    else if (nextChar == -1) return Token.ERROR(scan, startLine, startPos);
                    else state = 12;
                    break;

                default:
                    break;
            }

            readChar();
            scan += c;
            c = (char)nextChar;

            if (clearScan) {
                scan = "";
                startLine = lineNum;
                startPos = charPos;
            }
        }
    }
    
    
    // OPTIONAL: add any additional helper or convenience methods
    //           that you find make for a cleaner design
    //           (useful for handling special case Tokens such as comments, id, numbers, etc.)

    private void clearWhitespace() {
        while (Character.isWhitespace(nextChar)) {
            readChar();
        }
    }
}
