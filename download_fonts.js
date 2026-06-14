const https = require('https');
const fs = require('fs');

const baseUrl = 'https://raw.githubusercontent.com/google/fonts/main/ofl/josefinsans/static/';
const files = ['JosefinSans-Regular.ttf', 'JosefinSans-Medium.ttf', 'JosefinSans-SemiBold.ttf', 'JosefinSans-Bold.ttf'];

fs.mkdirSync('app/src/main/res/font', { recursive: true });

function download(url, dest) {
    return new Promise((resolve, reject) => {
        https.get(url, (res) => {
            if (res.statusCode === 301 || res.statusCode === 302) {
                return download(res.headers.location, dest).then(resolve, reject);
            }
            if (res.statusCode !== 200) {
                return reject(new Error('Status ' + res.statusCode));
            }
            const file = fs.createWriteStream(dest);
            res.pipe(file);
            file.on('finish', () => {
                file.close(resolve);
            });
            file.on('error', err => {
                fs.unlink(dest, () => reject(err));
            });
        }).on('error', reject);
    });
}

Promise.all(files.map(f => {
    let targetFile = f.toLowerCase().replace('-', '_');
    return download(baseUrl + f, 'app/src/main/res/font/' + targetFile);
})).then(() => {
    console.log('Fonts downloaded successfully');
}).catch(err => {
    console.error('Failed downloading fonts:', err);
    process.exit(1);
});
