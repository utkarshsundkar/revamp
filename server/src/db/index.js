import mongoose from "mongoose";
import { DB_NAME } from "../constants.js";


const connectDB = async () => {
    try {
        let uri = process.env.MONGODB_URL;
        if (uri) {
            try {
                const fullUri = uri.endsWith('/') || uri.includes('?') ? uri : `${uri}/${DB_NAME}`;
                const connectionInstance = await mongoose.connect(fullUri, { serverSelectionTimeoutMS: 3000 });
                console.log(`\nMongoDB connected !! DB HOST: ${connectionInstance.connection.host}`);
                return;
            } catch (err) {
                console.log("Could not connect to specified MONGODB_URL, falling back to MongoMemoryServer...", err.message);
            }
        }
        
        console.log("Starting in-memory MongoDB (MongoMemoryServer)...");
        const { MongoMemoryServer } = await import("mongodb-memory-server");
        const mongod = await MongoMemoryServer.create();
        const memUri = mongod.getUri();
        const connectionInstance = await mongoose.connect(memUri);
        console.log(`\nMongoDB connected via MongoMemoryServer !! DB HOST: ${connectionInstance.connection.host}`);
    } catch (error) {
        console.log("MONGODB connection FAILED ", error);
        process.exit(1);
    }
}


export default connectDB