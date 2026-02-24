var d3svg = {
    // Create the tooltip container.
    svg: {},
    tooltip: {},
    dat: {},
    x: {},
    y: {},

    // Add the event listeners that show or hide the tooltip.
    bisect: d3.bisector(d => d.date).center,
    
};

function makeSVG(container, dat, width, height) {
    width = width || 1000;
    height = height || 180;

    const marginTop = 20;
    const marginRight = 30;
    const marginBottom = 30;
    const marginLeft = 40;
    
    width = Math.max(width, marginLeft * 2 + marginRight * 2);
    height = Math.max(height, marginTop * 2 + marginBottom * 2);

    d3svg.dat = dat;
    
    // Declare the x (horizontal position) scale.
    const x = d3svg.x = d3.scaleTime(d3.extent(dat, d => d.date), [marginLeft, width - marginRight]);

    // Declare the y (vertical position) scale.
    const y = d3svg.y = d3.scaleLinear([0, d3.max(dat, d => Math.floor(d.count * 1.1))], [height - marginBottom, marginTop]);

    // Declare the line generator.
    const line = d3.line()
            .x(d => x(d.date))
            .y(d => y(d.count));

    // Create the SVG container.
    const svg = d3svg.svg = d3.select(container).append("svg")
            .attr("viewBox", [0, 0, width, height])
            .attr("width", width)
            .attr("height", height)
            .attr("style", "font: 10px sans-serif;")
            .style("-webkit-tap-highlight-color", "transparent")
            .style("overflow", "visible")
            .on("pointerenter pointermove", pointermoved)
            .on("pointerleave", pointerleft)
            .on("touchstart", event => event.preventDefault());

    svg.append("rect")
            .attr("shape-rendering", "crispEdges")
            .attr("width", "100%")
            .attr("height", "100%")
            .attr("stroke", "#7dabd6")
            .attr("stroke-width", "1")
            .attr("fill", "#F8F8FF");

    svg.append("rect")
            .attr("x", marginLeft)
            .attr("y", marginTop)
            .attr("width", width - marginLeft - marginRight)
            .attr("height", height - marginTop - marginBottom)
            .attr("stroke", "#bbf")
            .attr("stroke-width", "1")
            .attr("fill", "#F0F0FF");

    // Add the x-axis.
    svg.append("g")
            .attr("transform", `translate(0,${height - marginBottom})`)
            .call(
                    d3.axisBottom(x)
                    .tickFormat(d3.timeFormat("%Y-%m-%d"))
                    .ticks(width / 80)
                    .tickSizeOuter(0)
                    )
            .call(g => g.selectAll(".tick line").clone()
                        .attr("y2", -height + marginTop + marginBottom)
                        .attr("stroke-opacity", 0.1))

    // Add the y-axis, remove the domain line, add grid lines and a label.
    svg.append("g")
            .attr("transform", `translate(${marginLeft},0)`)
            .call(d3.axisLeft(y).ticks(height / 40))
//      .call(g => g.select(".domain").remove())
            .call(g => g.selectAll(".tick line").clone()
                        .attr("x2", width - marginLeft - marginRight)
                        .attr("stroke-opacity", 0.1))
            .call(g => g.append("text")
                        .attr("x", -marginLeft)
                        .attr("y", 10)
                        .attr("fill", "currentColor")
                        .attr("text-anchor", "start")
                        //.text("^ Всего")
                        );

    // Append a path for the line.
    svg.append("path")
            .attr("fill", "none")
            .attr("stroke", "#00F")
            .attr("stroke-width", 1.5)
            .attr("d", line(dat));
    
    d3svg.tooltip = d3svg.svg.append("g");
}

function formatValue(value) {
    return value.toLocaleString("en"/*, {
     style: "currency",
     currency: "USD"
     }*/
            );
}

function formatDate(date) {
    return date.toLocaleString("ru", {
        month: "short",
        day: "numeric",
        year: "numeric",
//      timeZone: "UTC"
    });
}

function pointermoved(event) {
    const i = d3svg.bisect(d3svg.dat, d3svg.x.invert(d3.pointer(event)[0]));
    d3svg.tooltip.style("display", null);
    d3svg.tooltip.attr("transform", `translate(${d3svg.x(d3svg.dat[i].date)},${d3svg.y(d3svg.dat[i].count)})`);

    const path = d3svg.tooltip.selectAll("path")
            .data([, ])
            .join("path")
            .attr("fill", "white") // wheat")
            .attr("stroke", "black");

    const text = d3svg.tooltip.selectAll("text")
            .data([, ])
            .join("text")
            .call(text => text
                        .selectAll("tspan")
                        .data([formatDate(d3svg.dat[i].date), formatValue(d3svg.dat[i].count)])
                        .join("tspan")
                        .attr("x", 0)
                        .attr("y", (_, i) => `${i * 1.5}em`)
//          .attr("font-weight", (_, i) => i ? null : "bold")
                        .text((d, i) => (i ? "Количество: " : "Дата: ") + d));

    size(text, path);
}

function pointerleft() {
    d3svg.tooltip.style("display", "none");
}

// Wraps the text with a callout path of the correct size, as measured in the page.
function size(text, path) {
    const {x, y, width: w, height: h} = text.node().getBBox();
    text.attr("transform", `translate(${-w / 2},${15 - y})`);
    path.attr("d", `M${-w / 2 - 10},5H-5l5,-5l5,5H${w / 2 + 10}v${h + 20}h-${w + 20}z`);
}
  